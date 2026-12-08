package com.gmebe.compat;

import com.gmebe.GmebeClient;
import com.gmebe.client.GmebeRenderState;
import com.gmebe.config.EarsMode;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Talks to Ears without a compile-time dependency (the Ears jar is not on our classpath):
 *
 * <ul>
 *   <li>registers a com.unascribed.ears.api.iface.EarsInhibitor through a java.lang.reflect.Proxy;</li>
 *   <li>records whether MixinEarsCommon has neutralized EarsCommon.shouldSuppressElytra.</li>
 * </ul>
 *
 * The Ears peer handed to inhibitors is the AvatarRenderState being rendered (EarsLayerRenderer passes it as
 * the delegate's peer), whose settings MixinAvatarRenderer resolved when the state was extracted.
 */
public final class EarsBridge {
	private static final String ARTIFACT = "ears";

	private static volatile boolean inhibitorRegistered;
	private static volatile boolean elytraPatchActive;

	private EarsBridge() {
	}

	public static boolean isEarsLoaded() {
		return FabricLoader.getInstance().isModLoaded(ARTIFACT);
	}

	public static boolean isInhibitorRegistered() {
		return inhibitorRegistered;
	}

	/** True once Ears' own elytra suppression has been called and overridden at least once. */
	public static boolean isElytraPatchActive() {
		return elytraPatchActive;
	}

	/** Called by MixinEarsCommon each time shouldSuppressElytra is overridden. */
	public static void markElytraPatchActive() {
		if (!elytraPatchActive) {
			elytraPatchActive = true;
			GmebeClient.LOGGER.info("Ears' elytra suppression is neutralized - vanilla elytra are controlled by Give My Elytra Back, Ears!");
		}
	}

	public static void register() {
		try {
			ClassLoader loader = EarsBridge.class.getClassLoader();
			Class<?> inhibitorType = Class.forName("com.unascribed.ears.api.iface.EarsInhibitor", false, loader);
			Class<?> registry = Class.forName("com.unascribed.ears.api.registry.EarsInhibitorRegistry", true, loader);

			InvocationHandler handler = (proxy, method, args) -> invoke(proxy, method, args);
			Object inhibitor = Proxy.newProxyInstance(loader, new Class<?>[]{inhibitorType}, handler);

			Method register = registry.getMethod("register", String.class, inhibitorType);
			register.invoke(null, GmebeClient.MOD_ID, inhibitor);
			inhibitorRegistered = true;
			GmebeClient.LOGGER.info("Registered the Ears inhibitor");
		} catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
			GmebeClient.LOGGER.error("Could not register the Ears inhibitor - Ears elements will not react to elytra", e);
		}
	}

	private static Object invoke(Object proxy, Method method, Object[] args) {
		switch (method.getName()) {
			case "shouldInhibit":
				if (args != null && args.length == 2) {
					try {
						return shouldInhibit(args[0], args[1]);
					} catch (Throwable t) {
						return Boolean.FALSE;
					}
				}
				return Boolean.FALSE;
			case "hashCode":
				return System.identityHashCode(proxy);
			case "equals":
				return args != null && args.length == 1 && proxy == args[0];
			case "toString":
				return "GMEBE EarsInhibitor";
			default:
				return method.getReturnType() == boolean.class ? Boolean.FALSE : null;
		}
	}

	/**
	 * @param featureType a com.unascribed.ears.api.EarsFeatureType constant
	 * @param peer        the object Ears is rendering for
	 */
	private static boolean shouldInhibit(Object featureType, Object peer) {
		if (!(featureType instanceof Enum<?> feature) || !(peer instanceof AvatarRenderState state)) {
			return false;
		}
		if (!(state instanceof GmebeRenderState settings)) {
			return false;
		}
		EarsMode mode = settings.gmebe$earsMode();
		return mode != EarsMode.KEEP_ALL && mode.inhibits(feature.name());
	}
}
