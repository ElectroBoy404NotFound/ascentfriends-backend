package me.nikunjdoke.nidofy.controllers.priv;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import me.nikunjdoke.nidofy.dtos.MaterialCreateRequest;
import me.nikunjdoke.nidofy.dtos.MaterialFilesRequest;
import me.nikunjdoke.nidofy.dtos.MaterialUpdateRequest;
import me.nikunjdoke.nidofy.models.MaterialCategory;
import me.nikunjdoke.nidofy.responses.MaterialResponse;
import me.nikunjdoke.nidofy.responses.OkResponse;
import me.nikunjdoke.nidofy.responses.PagedResponse;
import me.nikunjdoke.nidofy.services.StudyMaterialService;

/** Notes, sums and other study files, organised by subject -> chapter. */
@RestController
public class MaterialController {
	private final StudyMaterialService materials;

	public MaterialController(StudyMaterialService materials) {
		this.materials = materials;
	}

	/** Browse / search. All filters optional; e.g. /materials?subjectId=1&category=SUMS&q=algebra */
	@GetMapping("/materials")
	public PagedResponse<MaterialResponse> search(@RequestParam(required = false) Long subjectId,
			@RequestParam(required = false) Long chapterId, @RequestParam(required = false) MaterialCategory category,
			@RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
		return materials.search(subjectId, chapterId, category, q, page, size);
	}

	@GetMapping("/chapters/{chapterId}/materials")
	public PagedResponse<MaterialResponse> listForChapter(@PathVariable Long chapterId, @RequestParam(required = false) MaterialCategory category,
			@RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
		return materials.search(null, chapterId, category, q, page, size);
	}

	/** multipart/form-data: title, [description], [textContent], [category], [files...] */
	@PostMapping(value = "/chapters/{chapterId}/materials", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<MaterialResponse> create(@PathVariable Long chapterId, @RequestParam String title,
			@RequestParam(required = false) String description, @RequestParam(required = false) String textContent,
			@RequestParam(defaultValue = "NOTES") MaterialCategory category,
			@RequestParam(value = "files", required = false) List<MultipartFile> files) {
		return ResponseEntity.status(HttpStatus.CREATED).body(materials.create(chapterId, title, description, textContent, category, files));
	}

	/** application/json: a material made of files already sent to POST /uploads?kind=material. */
	@PostMapping(value = "/chapters/{chapterId}/materials", consumes = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<MaterialResponse> createFromUploads(@PathVariable Long chapterId, @RequestBody MaterialCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(materials.createFromUploads(chapterId, request));
	}

	@PostMapping(value = "/materials/{id}/files", consumes = MediaType.APPLICATION_JSON_VALUE)
	public MaterialResponse addUploadedFiles(@PathVariable Long id, @Valid @RequestBody MaterialFilesRequest request) {
		return materials.addUploadedFiles(id, request.fileIds());
	}

	@GetMapping("/materials/{id}")
	public MaterialResponse get(@PathVariable Long id) {
		return materials.get(id);
	}

	@PutMapping("/materials/{id}")
	public MaterialResponse update(@PathVariable Long id, @Valid @RequestBody MaterialUpdateRequest request) {
		return materials.update(id, request);
	}

	@DeleteMapping("/materials/{id}")
	public OkResponse delete(@PathVariable Long id) {
		materials.delete(id);
		return new OkResponse("Material deleted");
	}

	/** multipart/form-data: files... */
	@PostMapping(value = "/materials/{id}/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public MaterialResponse addFiles(@PathVariable Long id, @RequestParam("files") List<MultipartFile> files) {
		return materials.addFiles(id, files);
	}

	@DeleteMapping("/materials/{id}/files/{fileId}")
	public MaterialResponse removeFile(@PathVariable Long id, @PathVariable Long fileId) {
		return materials.removeFile(id, fileId);
	}
}
