package com.gmebe.client;

import com.gmebe.config.EarsMode;

/**
 * Duck interface mixed into AvatarRenderState. The values are resolved once per extracted render state
 * (see MixinAvatarRenderer), so every later query during the same frame is a plain field read and a settings
 * change shows up on the very next frame.
 */
public interface GmebeRenderState {
	void gmebe$apply(boolean hideElytra, EarsMode earsMode);

	/** True if vanilla elytra must not be drawn for this avatar. */
	boolean gmebe$hideElytra();

	/** Effective Ears mode for this avatar; KEEP_ALL whenever no elytra is worn. */
	EarsMode gmebe$earsMode();
}
