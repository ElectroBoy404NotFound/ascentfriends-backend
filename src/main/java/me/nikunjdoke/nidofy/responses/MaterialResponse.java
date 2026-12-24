package me.nikunjdoke.nidofy.responses;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import com.fasterxml.jackson.annotation.JsonInclude;

import me.nikunjdoke.nidofy.models.MaterialCategory;
import me.nikunjdoke.nidofy.models.StudyMaterial;

/** textContent is omitted from list results (hasText tells you whether it exists). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MaterialResponse(Long id, Long chapterId, String chapterTitle, Long subjectId, String subjectName, String title,
		String description, boolean hasText, String textContent, MaterialCategory category, UserSummary uploadedBy,
		List<FileResponse> files, LocalDateTime createdAt, LocalDateTime updatedAt, List<ChapterRef> chapters) {
	public record ChapterRef(Long id, int chapterNumber, String title, Long subjectId, String subjectName) {
	}

	public static MaterialResponse of(StudyMaterial m, boolean includeText) {
		boolean hasText = m.getTextContent() != null && !m.getTextContent().isBlank();
		return new MaterialResponse(m.getId(), m.getChapter().getId(), m.getChapter().getTitle(), m.getChapter().getSubject().getId(),
				m.getChapter().getSubject().getName(), m.getTitle(), m.getDescription(), hasText,
				includeText ? m.getTextContent() : null, m.getCategory(), UserSummary.of(m.getUploadedBy()),
				m.getFiles().stream().map(FileResponse::of).toList(), m.getCreatedAt(), m.getUpdatedAt(),
				Stream.concat(Stream.of(m.getChapter()), m.getExtraChapters().stream())
						.map(c -> new ChapterRef(c.getId(), c.getChapterNumber(), c.getTitle(), c.getSubject().getId(), c.getSubject().getName()))
						.toList());
	}
}
