package me.nikunjdoke.nidofy.dtos;

import java.time.LocalDate;
import java.util.List;

import me.nikunjdoke.nidofy.models.ExamType;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TestPaperUpdateRequest(
		@NotBlank @Size(max = 200) String title,
		@NotNull ExamType examType,
		@Size(max = 20) String academicYear,
		LocalDate examDate,
		@Min(1) Integer maxMarks,
		@Size(max = 1000) String description,
		List<Long> subjectIds,
		List<Long> chapterIds) {
}
