package me.nikunjdoke.nidofy.services;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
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
import me.nikunjdoke.nidofy.dtos.MaterialCreateRequest;
import me.nikunjdoke.nidofy.dtos.MaterialUpdateRequest;
import me.nikunjdoke.nidofy.exceptions.InvalidRequestException;
import me.nikunjdoke.nidofy.exceptions.NotFoundException;
import me.nikunjdoke.nidofy.models.AuditAction;
import me.nikunjdoke.nidofy.models.Chapter;
import me.nikunjdoke.nidofy.models.MaterialCategory;
import me.nikunjdoke.nidofy.models.StoredFile;
import me.nikunjdoke.nidofy.models.StudyMaterial;
import me.nikunjdoke.nidofy.models.User;
import me.nikunjdoke.nidofy.repositories.ChapterRepository;
import me.nikunjdoke.nidofy.repositories.StoredFileRepository;
import me.nikunjdoke.nidofy.repositories.StudyMaterialRepository;
import me.nikunjdoke.nidofy.responses.MaterialResponse;
import me.nikunjdoke.nidofy.responses.PagedResponse;

@Service
public class StudyMaterialService {
	private static final int MAX_FILES_PER_MATERIAL = 100;

	private final StoredFileRepository storedFiles;
	private final StudyMaterialRepository materials;
	private final ChapterRepository chapters;
	private final FileStorageService storage;
	private final CurrentUser currentUser;
	private final AuditService audit;

	public StudyMaterialService(StudyMaterialRepository materials, ChapterRepository chapters, FileStorageService storage,
			CurrentUser currentUser, AuditService audit, StoredFileRepository storedFiles) {
		this.storedFiles = storedFiles;
		this.materials = materials;
		this.chapters = chapters;
		this.storage = storage;
		this.currentUser = currentUser;
		this.audit = audit;
	}

	/** Lists/searches materials. Every filter is optional. Text content is left out of the results. */
	@Transactional(readOnly = true)
	public PagedResponse<MaterialResponse> search(Long subjectId, Long chapterId, MaterialCategory category, String q, int page, int size) {
		Specification<StudyMaterial> spec = (root, query, cb) -> {
			List<Predicate> ps = new ArrayList<>();
			Join<StudyMaterial, Chapter> chapter = root.join("chapter");
			if (chapterId != null) {
				Subquery<Long> extra = query.subquery(Long.class);
				Root<StudyMaterial> material = extra.correlate(root);
				Join<StudyMaterial, Chapter> c = material.join("extraChapters");
				extra.select(c.<Long>get("id")).where(cb.equal(c.get("id"), chapterId));
				ps.add(cb.or(cb.equal(chapter.get("id"), chapterId), cb.exists(extra)));
			}
			if (subjectId != null) {
				Subquery<Long> extra = query.subquery(Long.class);
				Root<StudyMaterial> material = extra.correlate(root);
				Join<StudyMaterial, Chapter> c = material.join("extraChapters");
				extra.select(c.<Long>get("id")).where(cb.equal(c.get("subject").get("id"), subjectId));
				ps.add(cb.or(cb.equal(chapter.get("subject").get("id"), subjectId), cb.exists(extra)));
			}
			if (category != null)
				ps.add(cb.equal(root.get("category"), category));
			if (q != null && !q.isBlank()) {
				String like = "%" + Texts.likeEscape(q.trim().toLowerCase()) + "%";
				ps.add(cb.or(cb.like(cb.lower(root.<String>get("title")), like, '\\'),
						cb.like(cb.lower(root.<String>get("description")), like, '\\')));
			}
			return cb.and(ps.toArray(new Predicate[0]));
		};
		Page<StudyMaterial> result = materials.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
				Sort.by(Sort.Direction.DESC, "createdAt", "id")));
		return PagedResponse.of(result.map(m -> MaterialResponse.of(m, false)));
	}

	@Transactional(readOnly = true)
	public MaterialResponse get(Long id) {
		return MaterialResponse.of(find(id), true);
	}

	@Transactional
	public MaterialResponse create(Long chapterId, String title, String description, String textContent, MaterialCategory category,
			List<MultipartFile> files) {
		Chapter chapter = chapters.findById(chapterId)
				.orElseThrow(() -> new NotFoundException("No chapter with id %d exists!".formatted(chapterId)));
		title = Texts.required(title, "title", 200);
		description = Texts.optional(description, "description", 2000);
		textContent = Texts.optional(textContent, "textContent", 200000);
		List<MultipartFile> real = nonEmpty(files);
		if (real.isEmpty() && textContent == null)
			throw new InvalidRequestException("Add at least one file or some text!");

		User me = currentUser.getManaged();
		StudyMaterial m = new StudyMaterial();
		m.setChapter(chapter);
		m.setTitle(title);
		m.setDescription(description);
		m.setTextContent(textContent);
		m.setCategory(category == null ? MaterialCategory.NOTES : category);
		m.setUploadedBy(me);
		for (MultipartFile f : real)
			m.getFiles().add(storage.storeAny(f, FileStorageService.Category.MATERIAL, me));
		m = materials.save(m);

		audit.log(AuditAction.MATERIAL_CREATED, "StudyMaterial", m.getId(),
				"chapterId=%d title=%s category=%s files=%s".formatted(chapterId, title, m.getCategory(), fileNames(m.getFiles())));
		return MaterialResponse.of(m, true);
	}

	@Transactional
	public MaterialResponse update(Long id, MaterialUpdateRequest r) {
		StudyMaterial m = find(id);
		currentUser.requireOwnerOrAdmin(m.getUploadedBy());
		String text = Texts.blankToNull(r.textContent());
		if (text == null && m.getFiles().isEmpty())
			throw new InvalidRequestException("A material needs at least a file or some text!");
		String oldTitle = m.getTitle();
		m.setTitle(r.title().trim());
		m.setDescription(Texts.blankToNull(r.description()));
		m.setTextContent(text);
		m.setCategory(r.category());
		if (r.chapterIds() != null)
			applyChapters(m, r.chapterIds());
		m = materials.save(m);
		audit.log(AuditAction.MATERIAL_UPDATED, "StudyMaterial", id, "title: '%s' -> '%s', category=%s".formatted(oldTitle, m.getTitle(), m.getCategory()));
		return MaterialResponse.of(m, true);
	}

	@Transactional
	public MaterialResponse addFiles(Long id, List<MultipartFile> files) {
		StudyMaterial m = find(id);
		currentUser.requireOwnerOrAdmin(m.getUploadedBy());
		List<MultipartFile> real = nonEmpty(files);
		if (real.isEmpty())
			throw new InvalidRequestException("No files were uploaded!");
		User me = currentUser.getManaged();
		List<StoredFile> added = new ArrayList<>();
		for (MultipartFile f : real)
			added.add(storage.storeAny(f, FileStorageService.Category.MATERIAL, me));
		m.getFiles().addAll(added);
		m = materials.save(m);
		audit.log(AuditAction.MATERIAL_FILE_ADDED, "StudyMaterial", id, "files=" + fileNames(added));
		return MaterialResponse.of(m, true);
	}

	/** Same as create, but the files were already uploaded one by one. */
	@Transactional
	public MaterialResponse createFromUploads(Long chapterId, MaterialCreateRequest r) {
		Chapter chapter = chapters.findById(chapterId)
				.orElseThrow(() -> new NotFoundException("No chapter with id %d exists!".formatted(chapterId)));
		String title = Texts.required(r.title(), "title", 200);
		String textContent = Texts.optional(r.textContent(), "textContent", 200000);
		List<Long> fileIds = r.fileIds() == null ? List.of() : r.fileIds();
		if (fileIds.isEmpty() && textContent == null)
			throw new InvalidRequestException("Add at least one file or some text!");

		User me = currentUser.getManaged();
		StudyMaterial m = new StudyMaterial();
		m.setChapter(chapter);
		applyChapters(m, Stream.concat(Stream.of(chapterId), r.chapterIds() == null ? Stream.<Long>empty() : r.chapterIds().stream()).toList());
		m.setTitle(title);
		m.setDescription(Texts.optional(r.description(), "description", 2000));
		m.setTextContent(textContent);
		m.setCategory(r.category() == null ? MaterialCategory.NOTES : r.category());
		m.setUploadedBy(me);
		attachUploads(m, fileIds, me);
		m = materials.save(m);

		audit.log(AuditAction.MATERIAL_CREATED, "StudyMaterial", m.getId(),
				"chapterId=%d title=%s category=%s files=%d".formatted(chapterId, title, m.getCategory(), fileIds.size()));
		return MaterialResponse.of(m, true);
	}

	@Transactional
	public MaterialResponse addUploadedFiles(Long id, List<Long> fileIds) {
		StudyMaterial m = find(id);
		currentUser.requireOwnerOrAdmin(m.getUploadedBy());
		attachUploads(m, fileIds, currentUser.getManaged());
		m = materials.save(m);
		audit.log(AuditAction.MATERIAL_FILE_ADDED, "StudyMaterial", id, "count=%d".formatted(fileIds.size()));
		return MaterialResponse.of(m, true);
	}

	private void attachUploads(StudyMaterial m, List<Long> fileIds, User uploader) {
		if (m.getFiles().size() + fileIds.size() > MAX_FILES_PER_MATERIAL)
			throw new InvalidRequestException("A material can have at most %d files!".formatted(MAX_FILES_PER_MATERIAL));
		int next = m.getFiles().stream().mapToInt(StoredFile::getSortOrder).max().orElse(0) + 1;
		for (Long fileId : fileIds) {
			if (fileId == null || storedFiles.claim(fileId, uploader.getId()) != 1)
				throw new InvalidRequestException("An uploaded file is no longer available. Remove it and add it again!");
			StoredFile f = storedFiles.findById(fileId).orElseThrow();
			f.setSortOrder(next++);
			m.getFiles().add(f);
		}
	}

	/** Files the material under the given chapters, keeping the current primary one if it is still picked. */
	private void applyChapters(StudyMaterial m, List<Long> chapterIds) {
		Set<Long> ids = chapterIds.stream().filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));
		if (ids.isEmpty())
			throw new InvalidRequestException("Pick at least one chapter!");
		List<Chapter> selected = ids.stream().map(id -> chapters.findById(id)
				.orElseThrow(() -> new NotFoundException("No chapter with id %d exists!".formatted(id)))).toList();
		Chapter primary = ids.contains(m.getChapter().getId()) ? m.getChapter() : selected.get(0);
		m.setChapter(primary);
		m.getExtraChapters().clear();
		selected.stream().filter(c -> !c.getId().equals(primary.getId())).forEach(m.getExtraChapters()::add);
	}

	@Transactional
	public MaterialResponse removeFile(Long id, Long fileId) {
		StudyMaterial m = find(id);
		currentUser.requireOwnerOrAdmin(m.getUploadedBy());
		StoredFile target = m.getFiles().stream().filter(f -> f.getId().equals(fileId)).findFirst()
				.orElseThrow(() -> new NotFoundException("That file doesn't belong to this material!"));
		if (m.getFiles().size() == 1 && Texts.blankToNull(m.getTextContent()) == null)
			throw new InvalidRequestException("This is the only content of the material - delete the material instead!");
		m.getFiles().remove(target);
		m = materials.save(m);
		storage.deleteFilesAfterCommit(List.of(target.getStoragePath()));
		audit.log(AuditAction.MATERIAL_FILE_REMOVED, "StudyMaterial", id, "file=%s (id %d)".formatted(target.getOriginalName(), fileId));
		return MaterialResponse.of(m, true);
	}

	@Transactional
	public void delete(Long id) {
		StudyMaterial m = find(id);
		currentUser.requireOwnerOrAdmin(m.getUploadedBy());
		String title = m.getTitle();
		int fileCount = m.getFiles().size();
		removeWithFiles(m);
		audit.log(AuditAction.MATERIAL_DELETED, "StudyMaterial", id, "title=%s, filesDeleted=%d".formatted(title, fileCount));
	}

	/** No permission check - used when a whole chapter is deleted. Not audited per item (the chapter delete is). */
	@Transactional
	public void deleteAllInChapter(Long chapterId) {
		for (StudyMaterial m : materials.findByChapterId(chapterId)) {
			m.getExtraChapters().removeIf(c -> c.getId().equals(chapterId));
			if (!m.getChapter().getId().equals(chapterId))
				continue;
			if (m.getExtraChapters().isEmpty()) {
				removeWithFiles(m);
				continue;
			}
			// also filed elsewhere, so keep it and promote another chapter
			Chapter next = m.getExtraChapters().iterator().next();
			m.getExtraChapters().remove(next);
			m.setChapter(next);
		}
	}

	private void removeWithFiles(StudyMaterial m) {
		List<String> paths = m.getFiles().stream().map(StoredFile::getStoragePath).toList();
		materials.delete(m);
		storage.deleteFilesAfterCommit(paths);
	}

	private StudyMaterial find(Long id) {
		return materials.findById(id).orElseThrow(() -> new NotFoundException("No material with id %d exists!".formatted(id)));
	}

	static List<MultipartFile> nonEmpty(List<MultipartFile> files) {
		List<MultipartFile> real = files == null ? List.of() : files.stream().filter(f -> f != null && !f.isEmpty()).toList();
		if (real.size() > FileStorageService.MAX_FILES_PER_REQUEST)
			throw new InvalidRequestException("At most %d files can be uploaded at once!".formatted(FileStorageService.MAX_FILES_PER_REQUEST));
		return real;
	}

	private static String fileNames(List<StoredFile> files) {
		return files.stream().map(StoredFile::getOriginalName).toList().toString();
	}
}
