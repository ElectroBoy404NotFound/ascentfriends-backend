package me.nikunjdoke.nidofy.dtos;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** chapterNumber is optional on create (the next free number is used). */
public record ChapterRequest(
		@Min(1) Integer chapterNumber,
		@NotBlank @Size(max = 200) String title,
		@Size(max = 1000) String description) {
}
