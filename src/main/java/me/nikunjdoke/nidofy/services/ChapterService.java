package me.nikunjdoke.nidofy.services;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import me.nikunjdoke.nidofy.dtos.ChapterRequest;
import me.nikunjdoke.nidofy.exceptions.InvalidRequestException;
import me.nikunjdoke.nidofy.exceptions.NotFoundException;
import me.nikunjdoke.nidofy.exceptions.UnprivilagedExpection;
import me.nikunjdoke.nidofy.models.AuditAction;
import me.nikunjdoke.nidofy.models.Chapter;
import me.nikunjdoke.nidofy.models.Subject;
import me.nikunjdoke.nidofy.repositories.ChapterRepository;
import me.nikunjdoke.nidofy.repositories.StudyMaterialRepository;
import me.nikunjdoke.nidofy.repositories.SubjectRepository;
import me.nikunjdoke.nidofy.repositories.TestPaperRepository;
import me.nikunjdoke.nidofy.responses.ChapterResponse;

@Service
public class ChapterService {
	private final ChapterRepository chapters;
	private final SubjectRepository subjects;
	private final StudyMaterialRepository materials;
	private final StudyMaterialService materialService;
	private final CurrentUser currentUser;
	private final AuditService audit;
	private final TestPaperRepository testPapers;

	public ChapterService(ChapterRepository chapters, SubjectRepository subjects, StudyMaterialRepository materials,
			StudyMaterialService materialService, CurrentUser currentUser, AuditService audit, TestPaperRepository testPapers) {
		this.testPapers = testPapers;
		this.chapters = chapters;
		this.subjects = subjects;
		this.materials = materials;
		this.materialService = materialService;
		this.currentUser = currentUser;
		this.audit = audit;
	}

	@Transactional(readOnly = true)
	public List<ChapterResponse> listForSubject(Long subjectId) {
		if (!subjects.existsById(subjectId))
			throw new NotFoundException("No subject with id %d exists!".formatted(subjectId));
		return chapters.findBySubjectIdOrderByChapterNumberAscTitleAsc(subjectId).stream()
				.map(c -> ChapterResponse.of(c, materials.countByChapterId(c.getId()))).toList();
	}

	@Transactional(readOnly = true)
	public ChapterResponse get(Long id) {
		Chapter c = find(id);
		return ChapterResponse.of(c, materials.countByChapterId(id));
	}

	@Transactional
	public ChapterResponse create(Long subjectId, ChapterRequest r) {
		Subject subject = subjects.findById(subjectId)
				.orElseThrow(() -> new NotFoundException("No subject with id %d exists!".formatted(subjectId)));
		int number = r.chapterNumber() != null ? r.chapterNumber() : chapters.findMaxChapterNumber(subjectId) + 1;
		if (chapters.existsBySubjectIdAndChapterNumber(subjectId, number))
			throw new InvalidRequestException("Chapter number %d already exists in this subject!".formatted(number));

		Chapter c = new Chapter();
		c.setSubject(subject);
		c.setChapterNumber(number);
		c.setTitle(r.title().trim());
		c.setDescription(Texts.blankToNull(r.description()));
		c.setCreatedBy(currentUser.getManaged());
		c = chapters.save(c);
		audit.log(AuditAction.CHAPTER_CREATED, "Chapter", c.getId(), "subjectId=%d number=%d title=%s".formatted(subjectId, number, c.getTitle()));
		return ChapterResponse.of(c, 0);
	}

	@Transactional
	public ChapterResponse update(Long id, ChapterRequest r) {
		Chapter c = find(id);
		currentUser.requireOwnerOrAdmin(c.getCreatedBy());
		int number = r.chapterNumber() != null ? r.chapterNumber() : c.getChapterNumber();
		if (chapters.existsBySubjectIdAndChapterNumberAndIdNot(c.getSubject().getId(), number, id))
			throw new InvalidRequestException("Chapter number %d already exists in this subject!".formatted(number));
		String oldTitle = c.getTitle();
		c.setChapterNumber(number);
		c.setTitle(r.title().trim());
		c.setDescription(Texts.blankToNull(r.description()));
		c = chapters.save(c);
		audit.log(AuditAction.CHAPTER_UPDATED, "Chapter", id, "title: '%s' -> '%s', number=%d".formatted(oldTitle, c.getTitle(), number));
		return ChapterResponse.of(c, materials.countByChapterId(id));
	}

	@Transactional
	public void delete(Long id) {
		Chapter c = find(id);
		long materialCount = materials.countByChapterId(id);
		boolean admin = currentUser.get().isAdmin();
		if (!admin && !(currentUser.isOwnerOrAdmin(c.getCreatedBy()) && materialCount == 0))
			throw new UnprivilagedExpection("Only an admin can delete a chapter that still has materials!");
		String title = c.getTitle();
		deleteCascade(c);
		audit.log(AuditAction.CHAPTER_DELETED, "Chapter", id, "title=%s, materialsDeleted=%d".formatted(title, materialCount));
	}

	/** Deletes the chapter and everything in it, without any permission check (callers must check). */
	@Transactional
	public void deleteCascade(Chapter c) {
		materialService.deleteAllInChapter(c.getId());
		testPapers.findByChaptersId(c.getId()).forEach(t -> t.getChapters().remove(c));
		chapters.delete(c);
	}

	private Chapter find(Long id) {
		return chapters.findById(id).orElseThrow(() -> new NotFoundException("No chapter with id %d exists!".formatted(id)));
	}
}
