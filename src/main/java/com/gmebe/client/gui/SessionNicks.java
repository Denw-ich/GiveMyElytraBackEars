package com.gmebe.client.gui;

import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

/**
 * Nicknames the user added in the GUI during this session. A nickname whose settings are all DEFAULT is not
 * stored in the config file, but it should stay visible in the list until the user resets or removes it.
 * Never written to disk.
 */
public final class SessionNicks {
	private static final Set<String> NICKS = new TreeSet<>();

	private SessionNicks() {
	}

	public static synchronized void add(String key) {
		NICKS.add(key);
	}

	public static synchronized void remove(String key) {
		NICKS.remove(key);
	}

	public static synchronized Set<String> all() {
		return Collections.unmodifiableSet(new TreeSet<>(NICKS));
	}

	public static synchronized void clear() {
		NICKS.clear();
	}
}
