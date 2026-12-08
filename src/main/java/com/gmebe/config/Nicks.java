package com.gmebe.config;

import java.util.Locale;

/** Nickname normalization shared by the config, the GUI and the commands. */
public final class Nicks {
	public static final int MAX_LENGTH = 32;

	private Nicks() {
	}

	/**
	 * @return the lower-cased key for a nickname, or null if the text is not a usable nickname
	 */
	public static String normalize(String raw) {
		if (raw == null) {
			return null;
		}
		String s = raw.trim();
		if (s.isEmpty() || s.length() > MAX_LENGTH) {
			return null;
		}
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (Character.isWhitespace(c) || Character.isISOControl(c)) {
				return null;
			}
		}
		return s.toLowerCase(Locale.ROOT);
	}
}
