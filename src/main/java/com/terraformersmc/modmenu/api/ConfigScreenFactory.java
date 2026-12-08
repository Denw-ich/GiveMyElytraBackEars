package com.terraformersmc.modmenu.api;

import net.minecraft.client.gui.screens.Screen;

/**
 * Compile-time stub of the Mod Menu API (same package, same shape as the real one).
 * It is excluded from the mod jar by build.gradle; at runtime the real Mod Menu classes are used.
 */
@FunctionalInterface
public interface ConfigScreenFactory<S extends Screen> {
	S create(Screen parent);
}
