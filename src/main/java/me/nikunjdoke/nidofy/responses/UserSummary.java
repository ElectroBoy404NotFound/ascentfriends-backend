package me.nikunjdoke.nidofy.responses;

import me.nikunjdoke.nidofy.models.User;

public record UserSummary(Long id, String username, String fullname) {
	/** Returns null for a deleted (null) user. */
	public static UserSummary of(User u) {
		return u == null ? null : new UserSummary(u.getId(), u.getUsername(), u.getFullname());
	}
}
