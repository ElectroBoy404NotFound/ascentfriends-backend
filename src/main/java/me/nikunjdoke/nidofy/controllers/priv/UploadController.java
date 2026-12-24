package me.nikunjdoke.nidofy.controllers.priv;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import me.nikunjdoke.nidofy.responses.FileResponse;
import me.nikunjdoke.nidofy.responses.OkResponse;
import me.nikunjdoke.nidofy.services.UploadService;

@RestController
public class UploadController {
	private final UploadService uploads;

	public UploadController(UploadService uploads) {
		this.uploads = uploads;
	}

	/** multipart/form-data with one file. kind=material accepts documents (field "file"), otherwise an "image". */
	@PostMapping(value = "/uploads", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<FileResponse> upload(@RequestParam(value = "image", required = false) MultipartFile image,
			@RequestParam(value = "file", required = false) MultipartFile file,
			@RequestParam(required = false) String kind) {
		boolean material = "material".equals(kind);
		return ResponseEntity.status(HttpStatus.CREATED).body(uploads.upload(file != null ? file : image, material));
	}

	@DeleteMapping("/uploads/{id}")
	public OkResponse discard(@PathVariable Long id) {
		uploads.discard(id);
		return new OkResponse("Upload removed");
	}
}
