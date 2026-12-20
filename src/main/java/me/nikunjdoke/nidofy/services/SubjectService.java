package me.nikunjdoke.nidofy.services;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import me.nikunjdoke.nidofy.dtos.SubjectRequest;
import me.nikunjdoke.nidofy.exceptions.InvalidRequestException;
import me.nikunjdoke.nidofy.exceptions.NotFoundException;
import me.nikunjdoke.nidofy.exceptions.UnprivilagedExpection;
import me.nikunjdoke.nidofy.models.AuditAction;
import me.nikunjdoke.nidofy.models.Chapter;
import me.nikunjdoke.nidofy.models.Subject;
import me.nikunjdoke.nidofy.repositories.ChapterRepository;
import me.nikunjdoke.nidofy.repositories.SubjectRepository;
import me.nikunjdoke.nidofy.repositories.TestPaperRepository;
import me.nikunjdoke.nidofy.responses.ChapterResponse;
import me.nikunjdoke.nidofy.responses.SubjectResponse;

@Service
public class SubjectService {
	private final SubjectRepository subjects;
	private final ChapterRepository chapters;
	private final TestPaperRepository testPapers;
	private final ChapterService chapterService;
	private final TestPaperService testPaperService;
	private final CurrentUser currentUser;
	private final AuditService audit;

	public SubjectService(SubjectRepository subjects, ChapterRepository chapters, TestPaperRepository testPapers,
			ChapterService chapterService, TestPaperService testPaperService, CurrentUser currentUser, AuditService audit) {
		this.subjects = subjects;
		this.chapters = chapters;
		this.testPapers = testPapers;
		this.chapterService = chapterService;
		this.testPaperService = testPaperService;
		this.currentUser = currentUser;
		this.audit = audit;
	}

	@Transactional(readOnly = true)
	public List<SubjectResponse> list() {
		return subjects.findAll(Sort.by("name")).stream()
				.map(s -> SubjectResponse.of(s, chapters.countBySubjectId(s.getId()), testPapers.countBySubjectId(s.getId()), null)).toList();
	}

	/** One subject including its chapter list. */
	@Transactional(readOnly = true)
	public SubjectResponse get(Long id) {
		Subject s = find(id);
		List<ChapterResponse> chapterList = chapterService.listForSubject(id);
		return SubjectResponse.of(s, chapterList.size(), testPapers.countBySubjectId(id), chapterList);
	}

	@Transactional
	public SubjectResponse create(SubjectRequest r) {
		String name = r.name().trim();
		if (subjects.existsByNameIgnoreCase(name))
			throw new InvalidRequestException("A subject named '%s' already exists!".formatted(name));
		Subject s = new Subject();
		s.setName(name);
		s.setDescription(Texts.blankToNull(r.description()));
		s.setCreatedBy(currentUser.getManaged());
		s = subjects.save(s);
		audit.log(AuditAction.SUBJECT_CREATED, "Subject", s.getId(), "name=" + name);
		return SubjectResponse.of(s, 0, 0, null);
	}

	@Transactional
	public SubjectResponse update(Long id, SubjectRequest r) {
		Subject s = find(id);
		currentUser.requireOwnerOrAdmin(s.getCreatedBy());
		String name = r.name().trim();
		if (subjects.existsByNameIgnoreCaseAndIdNot(name, id))
			throw new InvalidRequestException("A subject named '%s' already exists!".formatted(name));
		String oldName = s.getName();
		s.setName(name);
		s.setDescription(Texts.blankToNull(r.description()));
		s = subjects.save(s);
		audit.log(AuditAction.SUBJECT_UPDATED, "Subject", id, "name: '%s' -> '%s'".formatted(oldName, name));
		return SubjectResponse.of(s, chapters.countBySubjectId(id), testPapers.countBySubjectId(id), null);
	}

	/**
	 * Admins can delete any subject (everything inside it is deleted too). The creator can only delete a subject
	 * that is still empty, so nobody can wipe out other people's uploads by accident.
	 */
	@Transactional
	public void delete(Long id) {
		Subject s = find(id);
		long chapterCount = chapters.countBySubjectId(id);
		long paperCount = testPapers.countBySubjectId(id);
		boolean empty = chapterCount == 0 && paperCount == 0;
		if (!currentUser.get().isAdmin() && !(empty && currentUser.isOwnerOrAdmin(s.getCreatedBy())))
			throw new UnprivilagedExpection("Only an admin can delete a subject that still has chapters or test papers!");

		for (Chapter c : chapters.findBySubjectIdOrderByChapterNumberAscTitleAsc(id))
			chapterService.deleteCascade(c);
		testPaperService.deleteAllInSubject(id);
		String name = s.getName();
		subjects.delete(s);
		audit.log(AuditAction.SUBJECT_DELETED, "Subject", id, "name=%s, chaptersDeleted=%d, testPapersDeleted=%d".formatted(name, chapterCount, paperCount));
	}

	private Subject find(Long id) {
		return subjects.findById(id).orElseThrow(() -> new NotFoundException("No subject with id %d exists!".formatted(id)));
	}
}
