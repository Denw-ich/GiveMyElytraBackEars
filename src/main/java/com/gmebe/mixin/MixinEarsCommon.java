package com.gmebe.mixin;

import com.gmebe.compat.EarsBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ears: EarsCommon.shouldSuppressElytra(EarsFeatures) is
 * {@code features != null && wingAnimationMode != NONE && wingMode != NONE} and is the only thing Ears'
 * MixinWingsLayer looks at before cancelling the vanilla elytra layer. Returning false here means Ears never
 * hides vanilla elytra by itself; visibility is decided per player by MixinWingsLayer (this mod) instead.
 *
 * Targeted by name, so Ears is not a compile-time dependency. GmebeMixinPlugin applies this class only when
 * Ears is installed; require = 0 keeps the game running if a future Ears removes the method.
 */
@Pseudo
@Mixin(targets = "com.unascribed.ears.common.EarsCommon")
public abstract class MixinEarsCommon {
	@Inject(method = "shouldSuppressElytra", at = @At("HEAD"), cancellable = true, require = 0)
	private static void gmebe$keepVanillaElytra(@Coerce Object features, CallbackInfoReturnable<Boolean> cir) {
		EarsBridge.markElytraPatchActive();
		cir.setReturnValue(false);
	}
}
