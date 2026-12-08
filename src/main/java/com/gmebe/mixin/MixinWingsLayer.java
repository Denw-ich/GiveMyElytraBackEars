package com.gmebe.mixin;

import com.gmebe.client.GmebeRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replacement for Ears' diy.y2k.five.thermite.mixin.MixinWingsLayer.
 *
 * Ears cancels WingsLayer.submit whenever the skin has Ears wings, which makes vanilla elytra vanish for such
 * skins no matter what. That decision is neutralized in MixinEarsCommon; from here on this class is the only
 * authority on vanilla elytra visibility: they are cancelled only when the player's resolved setting is OFF.
 *
 * Priority 1500 keeps this mixin applied after Ears' (default 1000). Because Ears' mixin no longer cancels
 * anything, the outcome does not depend on the order in which the two HEAD injectors run.
 */
@Mixin(value = WingsLayer.class, priority = 1500)
public abstract class MixinWingsLayer {
	@Inject(
			method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
			at = @At("HEAD"),
			cancellable = true
	)
	private void gmebe$submit(PoseStack poseStack, SubmitNodeCollector collector, int light, HumanoidRenderState state,
							  float yRot, float xRot, CallbackInfo ci) {
		if (state instanceof GmebeRenderState settings && settings.gmebe$hideElytra()) {
			ci.cancel();
		}
	}
}
