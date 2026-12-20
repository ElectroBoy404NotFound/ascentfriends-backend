package me.nikunjdoke.nidofy.responses;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;

import me.nikunjdoke.nidofy.models.Drawing;
import me.nikunjdoke.nidofy.models.DrawingVisibility;

/** canvasData is omitted from list results because it can be large. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DrawingResponse(Long id, String title, Integer width, Integer height, DrawingVisibility visibility, UserSummary owner,
		FileResponse preview, String canvasData, LocalDateTime createdAt, LocalDateTime updatedAt) {
	public static DrawingResponse of(Drawing d, boolean includeCanvas) {
		return new DrawingResponse(d.getId(), d.getTitle(), d.getWidth(), d.getHeight(), d.getVisibility(), UserSummary.of(d.getOwner()),
				FileResponse.of(d.getPreviewFile()), includeCanvas ? d.getCanvasData() : null, d.getCreatedAt(), d.getUpdatedAt());
	}
}
