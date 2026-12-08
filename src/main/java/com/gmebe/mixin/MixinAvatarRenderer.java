package com.gmebe.mixin;

import com.gmebe.client.ElytraRules;
import com.gmebe.client.GmebeRenderState;
import com.gmebe.config.EarsMode;
import com.gmebe.config.GmebeConfig;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Resolves the effective settings for the avatar's nickname once per extracted render state.
 * Runs at TAIL so the chest equipment is already copied into the state.
 */
@Mixin(AvatarRenderer.class)
public abstract class MixinAvatarRenderer {
	@Inject(
			method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
			at = @At("TAIL")
	)
	private void gmebe$resolveSettings(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		GmebeConfig.Resolved resolved = GmebeConfig.get().resolve(avatar.getName().getString());
		boolean wearingElytra = ElytraRules.isWearingElytra(state.chestEquipment);

		// Ears elements are only touched while an elytra is worn.
		EarsMode earsMode = wearingElytra ? resolved.earsMode() : EarsMode.KEEP_ALL;
		((GmebeRenderState) (Object) state).gmebe$apply(!resolved.elytraVisible(), earsMode);
	}
}
