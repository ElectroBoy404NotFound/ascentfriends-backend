package me.nikunjdoke.nidofy.dtos;

import me.nikunjdoke.nidofy.models.DrawingVisibility;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * canvasData is whatever JSON the frontend canvas wants to persist.
 * previewImage is optional: a PNG as base64 or a data URL ("data:image/png;base64,...").
 * On update, omitting previewImage keeps the existing preview.
 */
public record DrawingRequest(
		@NotBlank @Size(max = 200) String title,
		@NotBlank String canvasData,
		@Min(1) @Max(20000) Integer width,
		@Min(1) @Max(20000) Integer height,
		DrawingVisibility visibility,
		String previewImage) {
}
