package me.nikunjdoke.nidofy.services;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import me.nikunjdoke.nidofy.dtos.TestPaperCreateRequest;
import me.nikunjdoke.nidofy.dtos.TestPaperUpdateRequest;
import me.nikunjdoke.nidofy.exceptions.InvalidRequestException;
import me.nikunjdoke.nidofy.exceptions.NotFoundException;
import me.nikunjdoke.nidofy.exceptions.UnprivilagedExpection;
import me.nikunjdoke.nidofy.models.AuditAction;
import me.nikunjdoke.nidofy.models.Chapter;
import me.nikunjdoke.nidofy.models.ExamType;
import me.nikunjdoke.nidofy.models.PageKind;
import me.nikunjdoke.nidofy.models.StoredFile;
import me.nikunjdoke.nidofy.models.Subject;
import me.nikunjdoke.nidofy.models.TestPaper;
import me.nikunjdoke.nidofy.models.TestPaperPage;
import me.nikunjdoke.nidofy.models.User;
import me.nikunjdoke.nidofy.repositories.ChapterRepository;
import me.nikunjdoke.nidofy.repositories.StoredFileRepository;
import me.nikunjdoke.nidofy.repositories.SubjectRepository;
import me.nikunjdoke.nidofy.repositories.TestPaperRepository;
import me.nikunjdoke.nidofy.responses.PagedResponse;
import me.nikunjdoke.nidofy.responses.TestPaperResponse;

@Service
public class TestPaperService {
	private final TestPaperRepository papers;
	private final SubjectRepository subjects;
	private final FileStorageService storage;
	private final CurrentUser currentUser;
	private final AuditService audit;
	private final StoredFileRepository files;
	private final ChapterRepository chapters;

	public TestPaperService(TestPaperRepository papers, SubjectRepository subjects, FileStorageService storage, CurrentUser currentUser,
			AuditService audit, StoredFileRepository files, ChapterRepository chapters) {
		this.files = files;
		this.chapters = chapters;
		this.papers = papers;
		this.subjects = subjects;
		this.storage = storage;
		this.currentUser = currentUser;
		this.audit = audit;
	}

	@Transactional(readOnly = true)
	public PagedResponse<TestPaperResponse> search(Long subjectId, ExamType examType, String academicYear, String q, int page, int size) {
		Specification<TestPaper> spec = (root, query, cb) -> {
			List<Predicate> ps = new ArrayList<>();
			if (subjectId != null) {
				Subquery<Long> extra = query.subquery(Long.class);
				Root<TestPaper> paper = extra.correlate(root);
				Join<TestPaper, Subject> s = paper.join("extraSubjects");
				extra.select(s.<Long>get("id")).where(cb.equal(s.get("id"), subjectId));
				ps.add(cb.or(cb.equal(root.get("subject").get("id"), subjectId), cb.exists(extra)));
			}
			if (examType != null)
				ps.add(cb.equal(root.get("examType"), examType));
			if (academicYear != null && !academicYear.isBlank())
				ps.add(cb.equal(root.get("academicYear"), academicYear.trim()));
			if (q != null && !q.isBlank()) {
				String like = "%" + Texts.likeEscape(q.trim().toLowerCase()) + "%";
				ps.add(cb.or(cb.like(cb.lower(root.<String>get("title")), like, '\\'),
						cb.like(cb.lower(root.<String>get("description")), like, '\\')));
			}
			return cb.and(ps.toArray(new Predicate[0]));
		};
		Page<TestPaper> result = papers.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
				Sort.by(Sort.Direction.DESC, "createdAt", "id")));
		return PagedResponse.of(result.map(TestPaperResponse::of));
	}

	@Transactional(readOnly = true)
	public TestPaperResponse get(Long id) {
		return TestPaperResponse.of(find(id));
	}

	/** Creates a test paper with its first images. At least one image (paper or solution) is required. */
	@Transactional
	public TestPaperResponse create(Long subjectId, String title, ExamType examType, String academicYear, LocalDate examDate,
			Integer maxMarks, String description, List<MultipartFile> paperImages, List<MultipartFile> solutionImages) {
		List<MultipartFile> paper = StudyMaterialService.nonEmpty(paperImages);
		List<MultipartFile> solution = StudyMaterialService.nonEmpty(solutionImages);
		if (paper.isEmpty() && solution.isEmpty())
			throw new InvalidRequestException("Upload at least one image of the paper or its solution key!");

		User me = currentUser.getManaged();
		TestPaper t = newPaper(subjectId, title, examType, academicYear, examDate, maxMarks, description, me);
		appendPages(t, PageKind.QUESTION_PAPER, paper, me);
		appendPages(t, PageKind.SOLUTION_KEY, solution, me);
		return saveCreated(t, paper.size(), solution.size());
	}

	/** Same as create, but the images were already uploaded one by one. */
	@Transactional
	public TestPaperResponse createFromUploads(Long subjectId, TestPaperCreateRequest r) {
		List<Long> paper = checkIds(r.paperFileIds());
		List<Long> solution = checkIds(r.solutionFileIds());
		if (paper.isEmpty() && solution.isEmpty())
			throw new InvalidRequestException("Upload at least one image of the paper or its solution key!");

		User me = currentUser.getManaged();
		TestPaper t = newPaper(subjectId, r.title(), r.examType(), r.academicYear(), r.examDate(), r.maxMarks(), r.description(), me);
		List<Long> subjectIds = Stream.concat(Stream.of(subjectId), r.subjectIds() == null ? Stream.empty() : r.subjectIds().stream()).toList();
		applyCoverage(t, subjectIds, r.chapterIds());
		attachUploads(t, PageKind.QUESTION_PAPER, paper, me);
		attachUploads(t, PageKind.SOLUTION_KEY, solution, me);
		return saveCreated(t, paper.size(), solution.size());
	}

	private TestPaper newPaper(Long subjectId, String title, ExamType examType, String academicYear, LocalDate examDate,
			Integer maxMarks, String description, User me) {
		Subject subject = subjects.findById(subjectId)
				.orElseThrow(() -> new NotFoundException("No subject with id %d exists!".formatted(subjectId)));
		title = Texts.required(title, "title", 200);
		academicYear = Texts.optional(academicYear, "academicYear", 20);
		description = Texts.optional(description, "description", 1000);
		if (maxMarks != null && maxMarks < 1)
			throw new InvalidRequestException("'maxMarks' must be at least 1!");
		TestPaper t = new TestPaper();
		t.setSubject(subject);
		t.setTitle(title);
		t.setExamType(examType == null ? ExamType.OTHER : examType);
		t.setAcademicYear(academicYear);
		t.setExamDate(examDate);
		t.setMaxMarks(maxMarks);
		t.setDescription(description);
		t.setUploadedBy(me);
		return papers.save(t);
	}

	private TestPaperResponse saveCreated(TestPaper t, int paperPages, int solutionPages) {
		t = papers.save(t);

		audit.log(AuditAction.TESTPAPER_CREATED, "TestPaper", t.getId(), "subjectId=%d title=%s paperPages=%d solutionPages=%d"
				.formatted(t.getSubject().getId(), t.getTitle(), paperPages, solutionPages));
		return TestPaperResponse.of(t);
	}

	@Transactional
	public TestPaperResponse update(Long id, TestPaperUpdateRequest r) {
		TestPaper t = find(id);
		currentUser.requireOwnerOrAdmin(t.getUploadedBy());
		String oldTitle = t.getTitle();
		t.setTitle(r.title().trim());
		t.setExamType(r.examType());
		t.setAcademicYear(Texts.blankToNull(r.academicYear()));
		t.setExamDate(r.examDate());
		t.setMaxMarks(r.maxMarks());
		t.setDescription(Texts.blankToNull(r.description()));
		if (r.subjectIds() != null || r.chapterIds() != null) {
			List<Long> subjectIds = r.subjectIds() != null ? r.subjectIds()
					: Stream.concat(Stream.of(t.getSubject()), t.getExtraSubjects().stream()).map(Subject::getId).toList();
			applyCoverage(t, subjectIds, r.chapterIds());
		}
		t = papers.save(t);
		audit.log(AuditAction.TESTPAPER_UPDATED, "TestPaper", id, "title: '%s' -> '%s'".formatted(oldTitle, t.getTitle()));
		return TestPaperResponse.of(t);
	}

	/** Anyone can add pages (e.g. a friend uploads the solution key later). Pages are numbered in upload order. */
	@Transactional
	public TestPaperResponse addPages(Long id, PageKind kind, List<MultipartFile> images) {
		TestPaper t = find(id);
		List<MultipartFile> real = StudyMaterialService.nonEmpty(images);
		if (real.isEmpty())
			throw new InvalidRequestException("No images were uploaded!");
		appendPages(t, kind, real, currentUser.getManaged());
		t = papers.save(t);
		audit.log(AuditAction.TESTPAPER_PAGES_ADDED, "TestPaper", id, "kind=%s count=%d".formatted(kind, real.size()));
		return TestPaperResponse.of(t);
	}

	@Transactional
	public TestPaperResponse addUploadedPages(Long id, PageKind kind, List<Long> fileIds) {
		TestPaper t = find(id);
		List<Long> ids = checkIds(fileIds);
		attachUploads(t, kind, ids, currentUser.getManaged());
		t = papers.save(t);
		audit.log(AuditAction.TESTPAPER_PAGES_ADDED, "TestPaper", id, "kind=%s count=%d".formatted(kind, ids.size()));
		return TestPaperResponse.of(t);
	}

	/** Allowed for the paper's owner, whoever uploaded that page, or an admin. */
	@Transactional
	public TestPaperResponse removePage(Long id, Long pageId) {
		TestPaper t = find(id);
		TestPaperPage page = t.getPages().stream().filter(p -> p.getId().equals(pageId)).findFirst()
				.orElseThrow(() -> new NotFoundException("That page doesn't belong to this test paper!"));
		User pageUploader = page.getFile().getUploadedBy();
		if (!currentUser.isOwnerOrAdmin(t.getUploadedBy()) && !currentUser.isOwnerOrAdmin(pageUploader))
			throw new UnprivilagedExpection("Only the test paper's owner, the person who uploaded the page, or an admin can do this!");
		String path = page.getFile().getStoragePath();
		t.getPages().remove(page);
		t = papers.save(t);
		storage.deleteFilesAfterCommit(List.of(path));
		audit.log(AuditAction.TESTPAPER_PAGE_REMOVED, "TestPaper", id, "pageId=%d kind=%s number=%d".formatted(pageId, page.getKind(), page.getPageNumber()));
		return TestPaperResponse.of(t);
	}

	@Transactional
	public void delete(Long id) {
		TestPaper t = find(id);
		currentUser.requireOwnerOrAdmin(t.getUploadedBy());
		String title = t.getTitle();
		int pages = t.getPages().size();
		removeWithFiles(t);
		audit.log(AuditAction.TESTPAPER_DELETED, "TestPaper", id, "title=%s, pagesDeleted=%d".formatted(title, pages));
	}

	/** No permission check - used when a whole subject is deleted. */
	@Transactional
	public void deleteAllInSubject(Long subjectId) {
		for (TestPaper t : papers.findBySubjectId(subjectId)) {
			t.getExtraSubjects().removeIf(s -> s.getId().equals(subjectId));
			if (!t.getSubject().getId().equals(subjectId))
				continue;
			if (t.getExtraSubjects().isEmpty()) {
				removeWithFiles(t);
				continue;
			}
			// the paper covers other subjects too, so keep it and promote one of them
			Subject next = t.getExtraSubjects().iterator().next();
			t.getExtraSubjects().remove(next);
			t.setSubject(next);
		}
	}

	/** Sets the covered subjects and chapters. A null chapterIds keeps the chapters that still fit. */
	private void applyCoverage(TestPaper t, List<Long> subjectIds, List<Long> chapterIds) {
		Set<Long> ids = subjectIds.stream().filter(Objects::nonNull).collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
		if (ids.isEmpty())
			throw new InvalidRequestException("Pick at least one subject!");
		List<Subject> selected = ids.stream().map(id -> subjects.findById(id)
				.orElseThrow(() -> new NotFoundException("No subject with id %d exists!".formatted(id)))).toList();
		Subject primary = ids.contains(t.getSubject().getId()) ? t.getSubject() : selected.get(0);
		t.setSubject(primary);
		t.getExtraSubjects().clear();
		selected.stream().filter(s -> !s.getId().equals(primary.getId())).forEach(t.getExtraSubjects()::add);

		if (chapterIds == null) {
			t.getChapters().removeIf(c -> !ids.contains(c.getSubject().getId()));
			return;
		}
		t.getChapters().clear();
		for (Long chapterId : chapterIds.stream().filter(Objects::nonNull).distinct().toList()) {
			Chapter c = chapters.findById(chapterId)
					.orElseThrow(() -> new NotFoundException("No chapter with id %d exists!".formatted(chapterId)));
			if (!ids.contains(c.getSubject().getId()))
				throw new InvalidRequestException("Chapter '%s' isn't part of the selected subjects!".formatted(c.getTitle()));
			t.getChapters().add(c);
		}
	}

	private void removeWithFiles(TestPaper t) {
		List<String> paths = t.getPages().stream().map(p -> p.getFile().getStoragePath()).toList();
		papers.delete(t);
		storage.deleteFilesAfterCommit(paths);
	}

	private void appendPages(TestPaper t, PageKind kind, List<MultipartFile> images, User uploader) {
		for (MultipartFile img : images)
			addPage(t, kind, storage.storeImage(img, FileStorageService.Category.TESTPAPER, uploader));
	}

	private void attachUploads(TestPaper t, PageKind kind, List<Long> fileIds, User uploader) {
		for (Long fileId : fileIds) {
			if (fileId == null || files.claim(fileId, uploader.getId()) != 1)
				throw new InvalidRequestException("An uploaded image is no longer available. Remove it and add it again!");
			StoredFile f = files.findById(fileId).orElseThrow();
			if (!f.getContentType().startsWith("image/"))
				throw new InvalidRequestException("Only image files (jpg, png, webp, gif) are allowed here!");
			addPage(t, kind, f);
		}
	}

	private void addPage(TestPaper t, PageKind kind, StoredFile f) {
		int next = t.getPages().stream().filter(p -> p.getKind() == kind).mapToInt(TestPaperPage::getPageNumber).max().orElse(0) + 1;
		TestPaperPage page = new TestPaperPage();
		page.setTestPaper(t);
		page.setKind(kind);
		page.setPageNumber(next);
		page.setFile(f);
		t.getPages().add(page);
	}

	private static List<Long> checkIds(List<Long> ids) {
		if (ids == null)
			return List.of();
		if (ids.size() > FileStorageService.MAX_FILES_PER_REQUEST)
			throw new InvalidRequestException("At most %d files can be uploaded at once!".formatted(FileStorageService.MAX_FILES_PER_REQUEST));
		return ids;
	}

	private TestPaper find(Long id) {
		return papers.findById(id).orElseThrow(() -> new NotFoundException("No test paper with id %d exists!".formatted(id)));
	}
}
