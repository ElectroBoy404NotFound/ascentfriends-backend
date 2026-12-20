package me.nikunjdoke.nidofy.responses;

import java.time.LocalDateTime;

import me.nikunjdoke.nidofy.models.AuditAction;
import me.nikunjdoke.nidofy.models.AuditLog;

public record AuditLogResponse(Long id, Long userId, String username, AuditAction action, String entityType, Long entityId,
		String details, String ipAddress, String userAgent, LocalDateTime createdAt) {
	public static AuditLogResponse of(AuditLog a) {
		return new AuditLogResponse(a.getId(), a.getUserId(), a.getUsername(), a.getAction(), a.getEntityType(), a.getEntityId(),
				a.getDetails(), a.getIpAddress(), a.getUserAgent(), a.getCreatedAt());
	}
}
