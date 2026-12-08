package com.gmebe.config;

import java.util.Locale;

/**
 * Vanilla elytra visibility. DEFAULT is only meaningful for per-player rules
 * ("use the global value"); the global setting is always ON or OFF.
 */
public enum ElytraMode {
	DEFAULT,
	ON,
	OFF;

	/** Translation key of the label, e.g. gmebe.on */
	public String langKey() {
		return "gmebe." + name().toLowerCase(Locale.ROOT);
	}

	/** Cycles DEFAULT -> ON -> OFF -> DEFAULT. */
	public ElytraMode next() {
		ElytraMode[] all = values();
		return all[(ordinal() + 1) % all.length];
	}

	public boolean isConcrete() {
		return this != DEFAULT;
	}
}
