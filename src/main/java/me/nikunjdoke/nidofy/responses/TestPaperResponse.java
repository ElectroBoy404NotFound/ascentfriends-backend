package me.nikunjdoke.nidofy.responses;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import me.nikunjdoke.nidofy.models.ExamType;
import me.nikunjdoke.nidofy.models.PageKind;
import me.nikunjdoke.nidofy.models.TestPaper;

public record TestPaperResponse(Long id, Long subjectId, String subjectName, String title, ExamType examType, String academicYear,
		LocalDate examDate, Integer maxMarks, String description, UserSummary uploadedBy,
		List<TestPaperPageResponse> questionPaperPages, List<TestPaperPageResponse> solutionKeyPages,
		LocalDateTime createdAt, LocalDateTime updatedAt) {
	public static TestPaperResponse of(TestPaper t) {
		List<TestPaperPageResponse> q = t.getPages().stream().filter(p -> p.getKind() == PageKind.QUESTION_PAPER)
				.map(TestPaperPageResponse::of).toList();
		List<TestPaperPageResponse> s = t.getPages().stream().filter(p -> p.getKind() == PageKind.SOLUTION_KEY)
				.map(TestPaperPageResponse::of).toList();
		return new TestPaperResponse(t.getId(), t.getSubject().getId(), t.getSubject().getName(), t.getTitle(), t.getExamType(),
				t.getAcademicYear(), t.getExamDate(), t.getMaxMarks(), t.getDescription(), UserSummary.of(t.getUploadedBy()), q, s,
				t.getCreatedAt(), t.getUpdatedAt());
	}
}
