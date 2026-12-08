package com.terraformersmc.modmenu.api;

/**
 * Compile-time stub of the Mod Menu API (only the part this mod uses).
 * It is excluded from the mod jar by build.gradle; at runtime the real Mod Menu classes are used.
 */
public interface ModMenuApi {
	default ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> null;
	}
}
