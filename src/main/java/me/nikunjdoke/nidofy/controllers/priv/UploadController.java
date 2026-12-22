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

	/** multipart/form-data: image (exactly one per request). */
	@PostMapping(value = "/uploads", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<FileResponse> upload(@RequestParam("image") MultipartFile image) {
		return ResponseEntity.status(HttpStatus.CREATED).body(uploads.uploadImage(image));
	}

	@DeleteMapping("/uploads/{id}")
	public OkResponse discard(@PathVariable Long id) {
		uploads.discard(id);
		return new OkResponse("Upload removed");
	}
}
