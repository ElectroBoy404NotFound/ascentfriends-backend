package me.nikunjdoke.nidofy.controllers.priv;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import me.nikunjdoke.nidofy.models.AuditAction;
import me.nikunjdoke.nidofy.responses.AuditLogResponse;
import me.nikunjdoke.nidofy.responses.PagedResponse;
import me.nikunjdoke.nidofy.services.AuditService;
import me.nikunjdoke.nidofy.services.CurrentUser;

/** Read-only access to the audit log. There is intentionally no endpoint that edits or deletes entries. */
@RestController
public class AuditController {
	private final AuditService audit;
	private final CurrentUser currentUser;

	public AuditController(AuditService audit, CurrentUser currentUser) {
		this.audit = audit;
		this.currentUser = currentUser;
	}

	/** Admin only. All filters optional; from/to are ISO date-times, e.g. 2026-12-01T00:00:00 */
	@GetMapping("/admin/audit")
	public PagedResponse<AuditLogResponse> search(@RequestParam(required = false) Long userId, @RequestParam(required = false) String username,
			@RequestParam(required = false) AuditAction action, @RequestParam(required = false) String entityType,
			@RequestParam(required = false) Long entityId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
		currentUser.requireAdmin();
		return audit.search(userId, username, action, entityType, entityId, from, to, page, size);
	}

	/** The current user's own activity. */
	@GetMapping("/audit/me")
	public PagedResponse<AuditLogResponse> mine(@RequestParam(required = false) AuditAction action,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
		return audit.search(currentUser.get().getId(), null, action, null, null, from, to, page, size);
	}
}
