package me.nikunjdoke.nidofy.controllers.priv;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import me.nikunjdoke.nidofy.dtos.TestPaperCreateRequest;
import me.nikunjdoke.nidofy.dtos.TestPaperPagesRequest;
import me.nikunjdoke.nidofy.dtos.TestPaperUpdateRequest;
import me.nikunjdoke.nidofy.models.ExamType;
import me.nikunjdoke.nidofy.models.PageKind;
import me.nikunjdoke.nidofy.responses.OkResponse;
import me.nikunjdoke.nidofy.responses.PagedResponse;
import me.nikunjdoke.nidofy.responses.TestPaperResponse;
import me.nikunjdoke.nidofy.services.TestPaperService;

/**
 * Past test papers and their solution keys, uploaded as images (a phone camera shot works the same as a file from disk -
 * both arrive here as an image file).
 */
@RestController
public class TestPaperController {
	private final TestPaperService papers;

	public TestPaperController(TestPaperService papers) {
		this.papers = papers;
	}

	@GetMapping("/testpapers")
	public PagedResponse<TestPaperResponse> search(@RequestParam(required = false) Long subjectId,
			@RequestParam(required = false) ExamType examType, @RequestParam(required = false) String academicYear,
			@RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
		return papers.search(subjectId, examType, academicYear, q, page, size);
	}

	@GetMapping("/subjects/{subjectId}/testpapers")
	public PagedResponse<TestPaperResponse> listForSubject(@PathVariable Long subjectId, @RequestParam(required = false) ExamType examType,
			@RequestParam(required = false) String academicYear, @RequestParam(required = false) String q,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
		return papers.search(subjectId, examType, academicYear, q, page, size);
	}

	/**
	 * multipart/form-data: title, [examType], [academicYear], [examDate=yyyy-MM-dd], [maxMarks], [description],
	 * [paperImages...], [solutionImages...] (at least one image overall). Image order = page order.
	 */
	@PostMapping(value = "/subjects/{subjectId}/testpapers", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<TestPaperResponse> create(@PathVariable Long subjectId, @RequestParam String title,
			@RequestParam(defaultValue = "OTHER") ExamType examType, @RequestParam(required = false) String academicYear,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate examDate,
			@RequestParam(required = false) Integer maxMarks, @RequestParam(required = false) String description,
			@RequestParam(value = "paperImages", required = false) List<MultipartFile> paperImages,
			@RequestParam(value = "solutionImages", required = false) List<MultipartFile> solutionImages) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(papers.create(subjectId, title, examType, academicYear, examDate, maxMarks, description, paperImages, solutionImages));
	}

	/** application/json: saves a test paper made of images already sent to POST /uploads. */
	@PostMapping(value = "/subjects/{subjectId}/testpapers", consumes = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<TestPaperResponse> createFromUploads(@PathVariable Long subjectId, @RequestBody TestPaperCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(papers.createFromUploads(subjectId, request));
	}

	@PostMapping(value = "/testpapers/{id}/pages", consumes = MediaType.APPLICATION_JSON_VALUE)
	public TestPaperResponse addUploadedPages(@PathVariable Long id, @Valid @RequestBody TestPaperPagesRequest request) {
		return papers.addUploadedPages(id, request.kind(), request.fileIds());
	}

	@GetMapping("/testpapers/{id}")
	public TestPaperResponse get(@PathVariable Long id) {
		return papers.get(id);
	}

	@PutMapping("/testpapers/{id}")
	public TestPaperResponse update(@PathVariable Long id, @Valid @RequestBody TestPaperUpdateRequest request) {
		return papers.update(id, request);
	}

	@DeleteMapping("/testpapers/{id}")
	public OkResponse delete(@PathVariable Long id) {
		papers.delete(id);
		return new OkResponse("Test paper deleted");
	}

	/** multipart/form-data: kind=QUESTION_PAPER|SOLUTION_KEY, images... */
	@PostMapping(value = "/testpapers/{id}/pages", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public TestPaperResponse addPages(@PathVariable Long id, @RequestParam PageKind kind, @RequestParam("images") List<MultipartFile> images) {
		return papers.addPages(id, kind, images);
	}

	@DeleteMapping("/testpapers/{id}/pages/{pageId}")
	public TestPaperResponse removePage(@PathVariable Long id, @PathVariable Long pageId) {
		return papers.removePage(id, pageId);
	}
}
