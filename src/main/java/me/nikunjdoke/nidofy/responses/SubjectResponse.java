package me.nikunjdoke.nidofy.responses;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import me.nikunjdoke.nidofy.models.Subject;

/** chapters is only filled for the single-subject endpoint. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record SubjectResponse(Long id, String name, String description, long chapterCount, long testPaperCount,
		UserSummary createdBy, LocalDateTime createdAt, LocalDateTime updatedAt, List<ChapterResponse> chapters) {
	public static SubjectResponse of(Subject s, long chapterCount, long testPaperCount, List<ChapterResponse> chapters) {
		return new SubjectResponse(s.getId(), s.getName(), s.getDescription(), chapterCount, testPaperCount,
				UserSummary.of(s.getCreatedBy()), s.getCreatedAt(), s.getUpdatedAt(), chapters);
	}
}
