package me.nikunjdoke.nidofy.responses;

import java.time.LocalDateTime;

import me.nikunjdoke.nidofy.models.Message;

public record MessageResponse(Long id, String content, UserSummary author, LocalDateTime createdAt) {
	public static MessageResponse of(Message m) {
		return new MessageResponse(m.getId(), m.getContent(), UserSummary.of(m.getAuthor()), m.getCreatedAt());
	}
}
