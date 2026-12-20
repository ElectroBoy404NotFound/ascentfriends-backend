package me.nikunjdoke.nidofy.responses;

import java.time.LocalDateTime;

import me.nikunjdoke.nidofy.models.Chapter;

public record ChapterResponse(Long id, Long subjectId, String subjectName, int chapterNumber, String title, String description,
		long materialCount, UserSummary createdBy, LocalDateTime createdAt, LocalDateTime updatedAt) {
	public static ChapterResponse of(Chapter c, long materialCount) {
		return new ChapterResponse(c.getId(), c.getSubject().getId(), c.getSubject().getName(), c.getChapterNumber(), c.getTitle(),
				c.getDescription(), materialCount, UserSummary.of(c.getCreatedBy()), c.getCreatedAt(), c.getUpdatedAt());
	}
}
