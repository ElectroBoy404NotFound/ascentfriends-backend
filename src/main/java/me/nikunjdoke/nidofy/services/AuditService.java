package me.nikunjdoke.nidofy.services;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.persistence.criteria.Predicate;
import jakarta.servlet.http.HttpServletRequest;
import me.nikunjdoke.nidofy.models.AuditAction;
import me.nikunjdoke.nidofy.models.AuditLog;
import me.nikunjdoke.nidofy.models.User;
import me.nikunjdoke.nidofy.repositories.AuditLogRepository;
import me.nikunjdoke.nidofy.responses.AuditLogResponse;
import me.nikunjdoke.nidofy.responses.PagedResponse;

/**
 * Writes and reads the audit log. Entries are only ever inserted.
 *
 * - log(...)         : joins the caller's transaction, so the action and its audit entry commit (or roll back) together.
 * - logIsolated(...) : always commits on its own; use it for failures (e.g. a failed login) where the caller will throw.
 */
@Service
public class AuditService {
	private static final Logger LOGGER = LoggerFactory.getLogger(AuditService.class);

	private final AuditLogRepository repo;
	private final CurrentUser currentUser;

	@Value("${audit.trust-forwarded-headers:false}")
	private boolean trustForwardedHeaders;

	public AuditService(AuditLogRepository repo, CurrentUser currentUser) {
		this.repo = repo;
		this.currentUser = currentUser;
	}

	/** Logs an action performed by the currently authenticated user. */
	public void log(AuditAction action, String entityType, Long entityId, String details) {
		User u = currentUser.getOrNull();
		save(u == null ? null : u.getId(), u == null ? null : u.getUsername(), action, entityType, entityId, details);
	}

	/** Logs an action on behalf of a specific user (login/signup, where the SecurityContext is not populated). */
	public void logAs(User user, AuditAction action, String entityType, Long entityId, String details) {
		save(user == null ? null : user.getId(), user == null ? null : user.getUsername(), action, entityType, entityId, details);
	}

	/** Logs in a new, independent transaction. Call from another bean so the proxy applies. */
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void logIsolated(Long userId, String username, AuditAction action, String entityType, Long entityId, String details) {
		save(userId, username, action, entityType, entityId, details);
	}

	private void save(Long userId, String username, AuditAction action, String entityType, Long entityId, String details) {
		AuditLog e = new AuditLog();
		e.setUserId(userId);
		e.setUsername(truncate(username, 255));
		e.setAction(action);
		e.setEntityType(truncate(entityType, 50));
		e.setEntityId(entityId);
		e.setDetails(truncate(details, 2000));
		HttpServletRequest req = currentRequest();
		if (req != null) {
			e.setIpAddress(truncate(clientIp(req), 64));
			e.setUserAgent(truncate(req.getHeader("User-Agent"), 255));
		}
		repo.save(e);
		LOGGER.info("AUDIT user={} action={} entity={}#{} details={}", username, action, entityType, entityId, details);
	}

	private HttpServletRequest currentRequest() {
		RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
		return attrs instanceof ServletRequestAttributes sra ? sra.getRequest() : null;
	}

	private String clientIp(HttpServletRequest req) {
		if (trustForwardedHeaders) {
			String xff = req.getHeader("X-Forwarded-For");
			if (xff != null && !xff.isBlank())
				return xff.split(",")[0].trim();
		}
		return req.getRemoteAddr();
	}

	private static String truncate(String s, int max) {
		if (s == null)
			return null;
		return s.length() <= max ? s : s.substring(0, max - 3) + "...";
	}

	// ------------------------------------------------------------------ reading

	@Transactional(readOnly = true)
	public PagedResponse<AuditLogResponse> search(Long userId, String username, AuditAction action, String entityType, Long entityId,
			LocalDateTime from, LocalDateTime to, int page, int size) {
		Specification<AuditLog> spec = (root, query, cb) -> {
			List<Predicate> ps = new ArrayList<>();
			if (userId != null)
				ps.add(cb.equal(root.get("userId"), userId));
			if (username != null && !username.isBlank())
				ps.add(cb.equal(cb.lower(root.<String>get("username")), username.trim().toLowerCase()));
			if (action != null)
				ps.add(cb.equal(root.get("action"), action));
			if (entityType != null && !entityType.isBlank())
				ps.add(cb.equal(root.get("entityType"), entityType.trim()));
			if (entityId != null)
				ps.add(cb.equal(root.get("entityId"), entityId));
			if (from != null)
				ps.add(cb.greaterThanOrEqualTo(root.<LocalDateTime>get("createdAt"), from));
			if (to != null)
				ps.add(cb.lessThanOrEqualTo(root.<LocalDateTime>get("createdAt"), to));
			return cb.and(ps.toArray(new Predicate[0]));
		};
		Page<AuditLog> result = repo.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200),
				Sort.by(Sort.Direction.DESC, "createdAt", "id")));
		return PagedResponse.of(result.map(AuditLogResponse::of));
	}
}
