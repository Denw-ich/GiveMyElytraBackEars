package com.gmebe.config;

import java.util.Locale;

/**
 * What happens to Ears elements while the player wears an elytra.
 * DEFAULT is only meaningful for per-player rules ("use the global value").
 */
public enum EarsMode {
	DEFAULT,
	/** Keep everything: ears, tail and Ears wings. */
	KEEP_ALL,
	/** Keep ears, tail and everything else, hide only the Ears wings. */
	KEEP_EARS_TAIL,
	/** Hide every Ears element while an elytra is worn. */
	HIDE_ALL;

	private static final EarsMode[] CONCRETE = {KEEP_ALL, KEEP_EARS_TAIL, HIDE_ALL};

	/** Long translation key, e.g. gmebe.ears.keep_all (DEFAULT -> gmebe.default). */
	public String langKey() {
		return this == DEFAULT ? "gmebe.default" : "gmebe.ears." + name().toLowerCase(Locale.ROOT);
	}

	/** Short translation key used on compact buttons. */
	public String shortLangKey() {
		return this == DEFAULT ? "gmebe.default.short" : "gmebe.ears.short." + name().toLowerCase(Locale.ROOT);
	}

	/** Cycles DEFAULT -> KEEP_ALL -> KEEP_EARS_TAIL -> HIDE_ALL -> DEFAULT. */
	public EarsMode next() {
		EarsMode[] all = values();
		return all[(ordinal() + 1) % all.length];
	}

	public boolean isConcrete() {
		return this != DEFAULT;
	}

	public static EarsMode[] concrete() {
		return CONCRETE.clone();
	}

	/**
	 * @param featureName name() of com.unascribed.ears.api.EarsFeatureType
	 * @return true if this mode hides the given Ears feature while an elytra is worn
	 */
	public boolean inhibits(String featureName) {
		return switch (this) {
			case HIDE_ALL -> true;
			case KEEP_EARS_TAIL -> "WINGS".equals(featureName);
			case KEEP_ALL, DEFAULT -> false;
		};
	}
}
