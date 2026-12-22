package me.nikunjdoke.nidofy.dtos;

import java.time.LocalDate;
import java.util.List;

import me.nikunjdoke.nidofy.models.ExamType;

/** JSON body: metadata plus ids from POST /uploads. List order = page order. */
public record TestPaperCreateRequest(String title, ExamType examType, String academicYear, LocalDate examDate,
		Integer maxMarks, String description, List<Long> paperFileIds, List<Long> solutionFileIds,
		List<Long> subjectIds, List<Long> chapterIds) {
}
