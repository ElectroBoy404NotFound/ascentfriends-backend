package me.nikunjdoke.nidofy.controllers.priv;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import me.nikunjdoke.nidofy.dtos.ChapterRequest;
import me.nikunjdoke.nidofy.dtos.SubjectRequest;
import me.nikunjdoke.nidofy.responses.ChapterResponse;
import me.nikunjdoke.nidofy.responses.OkResponse;
import me.nikunjdoke.nidofy.responses.SubjectResponse;
import me.nikunjdoke.nidofy.services.ChapterService;
import me.nikunjdoke.nidofy.services.SubjectService;

@RestController
public class SubjectController {
	private final SubjectService subjects;
	private final ChapterService chapters;

	public SubjectController(SubjectService subjects, ChapterService chapters) {
		this.subjects = subjects;
		this.chapters = chapters;
	}

	// ---------------------------------------------------------------- subjects

	@GetMapping("/subjects")
	public List<SubjectResponse> listSubjects() {
		return subjects.list();
	}

	@GetMapping("/subjects/{id}")
	public SubjectResponse getSubject(@PathVariable Long id) {
		return subjects.get(id);
	}

	@PostMapping("/subjects")
	public ResponseEntity<SubjectResponse> createSubject(@Valid @RequestBody SubjectRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(subjects.create(request));
	}

	@PutMapping("/subjects/{id}")
	public SubjectResponse updateSubject(@PathVariable Long id, @Valid @RequestBody SubjectRequest request) {
		return subjects.update(id, request);
	}

	@DeleteMapping("/subjects/{id}")
	public OkResponse deleteSubject(@PathVariable Long id) {
		subjects.delete(id);
		return new OkResponse("Subject deleted");
	}

	// ---------------------------------------------------------------- chapters

	@GetMapping("/subjects/{subjectId}/chapters")
	public List<ChapterResponse> listChapters(@PathVariable Long subjectId) {
		return chapters.listForSubject(subjectId);
	}

	@PostMapping("/subjects/{subjectId}/chapters")
	public ResponseEntity<ChapterResponse> createChapter(@PathVariable Long subjectId, @Valid @RequestBody ChapterRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(chapters.create(subjectId, request));
	}

	@GetMapping("/chapters/{id}")
	public ChapterResponse getChapter(@PathVariable Long id) {
		return chapters.get(id);
	}

	@PutMapping("/chapters/{id}")
	public ChapterResponse updateChapter(@PathVariable Long id, @Valid @RequestBody ChapterRequest request) {
		return chapters.update(id, request);
	}

	@DeleteMapping("/chapters/{id}")
	public OkResponse deleteChapter(@PathVariable Long id) {
		chapters.delete(id);
		return new OkResponse("Chapter deleted");
	}
}
