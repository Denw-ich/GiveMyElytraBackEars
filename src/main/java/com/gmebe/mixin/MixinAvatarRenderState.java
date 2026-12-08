package com.gmebe.mixin;

import com.gmebe.client.GmebeRenderState;
import com.gmebe.config.EarsMode;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Carries the resolved per-player settings from extractRenderState to the render layers. */
@Mixin(AvatarRenderState.class)
public class MixinAvatarRenderState implements GmebeRenderState {
	@Unique
	private boolean gmebe$hideElytra;

	@Unique
	private EarsMode gmebe$earsMode = EarsMode.KEEP_ALL;

	@Override
	public void gmebe$apply(boolean hideElytra, EarsMode earsMode) {
		this.gmebe$hideElytra = hideElytra;
		this.gmebe$earsMode = earsMode;
	}

	@Override
	public boolean gmebe$hideElytra() {
		return this.gmebe$hideElytra;
	}

	@Override
	public EarsMode gmebe$earsMode() {
		return this.gmebe$earsMode;
	}
}
