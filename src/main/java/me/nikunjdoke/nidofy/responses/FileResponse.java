package me.nikunjdoke.nidofy.responses;

import java.time.LocalDateTime;

import me.nikunjdoke.nidofy.models.StoredFile;

public record FileResponse(Long id, String name, String contentType, long sizeBytes, String url, LocalDateTime uploadedAt) {
	public static FileResponse of(StoredFile f) {
		if (f == null)
			return null;
		return new FileResponse(f.getId(), f.getOriginalName(), f.getContentType(), f.getSizeBytes(), "/files/" + f.getId(), f.getCreatedAt());
	}
}
