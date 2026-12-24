package me.nikunjdoke.nidofy.dtos;

import java.util.List;

import me.nikunjdoke.nidofy.models.MaterialCategory;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MaterialUpdateRequest(
		@NotBlank @Size(max = 200) String title,
		@Size(max = 2000) String description,
		@Size(max = 200000) String textContent,
		@NotNull MaterialCategory category,
		List<Long> chapterIds) {
}
