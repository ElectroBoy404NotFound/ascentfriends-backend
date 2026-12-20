package me.nikunjdoke.nidofy.services;

import me.nikunjdoke.nidofy.exceptions.InvalidRequestException;

final class Texts {
	private Texts() {
	}

	static String blankToNull(String s) {
		return s == null || s.isBlank() ? null : s.trim();
	}

	/** Trimmed, non-blank, at most max characters - otherwise a 400. */
	static String required(String s, String field, int max) {
		if (s == null || s.isBlank())
			throw new InvalidRequestException("'" + field + "' is required!");
		String t = s.trim();
		if (t.length() > max)
			throw new InvalidRequestException("'" + field + "' can be at most " + max + " characters!");
		return t;
	}

	/** Optional text: null/blank becomes null, too long is a 400. */
	static String optional(String s, String field, int max) {
		if (s == null || s.isBlank())
			return null;
		if (s.length() > max)
			throw new InvalidRequestException("'" + field + "' can be at most " + max + " characters!");
		return s.trim();
	}

	/** "%" and "_" in user search text must not act as LIKE wildcards. */
	static String likeEscape(String s) {
		return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
	}
}
