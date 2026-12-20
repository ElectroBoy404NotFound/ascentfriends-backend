package me.nikunjdoke.nidofy.services;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import me.nikunjdoke.nidofy.exceptions.UnprivilagedExpection;
import me.nikunjdoke.nidofy.repositories.UserRepository;
import me.nikunjdoke.nidofy.models.User;

/** Small helper around the SecurityContext used by all the new services/controllers. */
@Component
public class CurrentUser {
	private final UserRepository userRepository;

	public CurrentUser(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	/** The authenticated user as a managed entity of the current transaction (use this when setting foreign keys). */
	public User getManaged() {
		return userRepository.findById(get().getId()).orElseThrow(() -> new UnprivilagedExpection("Your account no longer exists!"));
	}

	/** The authenticated user; throws 403 if there isn't one. */
	public User get() {
		User u = getOrNull();
		if (u == null)
			throw new UnprivilagedExpection("Authentication is required!");
		return u;
	}

	public User getOrNull() {
		Authentication a = SecurityContextHolder.getContext().getAuthentication();
		if (a != null && a.getPrincipal() instanceof User u)
			return u;
		return null;
	}

	public void requireAdmin() {
		if (!get().isAdmin())
			throw new UnprivilagedExpection("You aren't privilaged enough to do this!");
	}

	/** True when the current user is an admin or is the given owner (owner may be null = deleted user). */
	public boolean isOwnerOrAdmin(User owner) {
		User me = get();
		return me.isAdmin() || (owner != null && owner.getId() == me.getId());
	}

	public void requireOwnerOrAdmin(User owner) {
		if (!isOwnerOrAdmin(owner))
			throw new UnprivilagedExpection("Only the creator or an admin can do this!");
	}
}
