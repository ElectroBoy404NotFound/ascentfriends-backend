package me.nikunjdoke.nidofy.controllers.priv;

import java.nio.charset.StandardCharsets;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import me.nikunjdoke.nidofy.models.StoredFile;
import me.nikunjdoke.nidofy.services.FileService;
import me.nikunjdoke.nidofy.services.FileStorageService;

@RestController
public class FileController {
	private final FileService fileService;
	private final FileStorageService storage;

	public FileController(FileService fileService, FileStorageService storage) {
		this.fileService = fileService;
		this.storage = storage;
	}

	/** Streams a stored file. Images/PDFs/text open inline; add ?download=true to force a download. */
	@GetMapping("/files/{id}")
	public ResponseEntity<Resource> download(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean download) {
		StoredFile f = fileService.getForDownload(id);
		Resource body = storage.load(f);
		boolean inline = !download && FileStorageService.isInline(f.getContentType());
		ContentDisposition cd = (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
				.filename(f.getOriginalName(), StandardCharsets.UTF_8).build();
		return ResponseEntity.ok().contentType(MediaType.parseMediaType(f.getContentType())).contentLength(f.getSizeBytes())
				.header(HttpHeaders.CONTENT_DISPOSITION, cd.toString()).header("X-Content-Type-Options", "nosniff")
				.cacheControl(CacheControl.noCache().cachePrivate()).body(body);
	}
}
