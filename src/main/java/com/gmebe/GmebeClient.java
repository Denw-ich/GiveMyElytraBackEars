package com.gmebe;

import com.gmebe.client.GmebeCommands;
import com.gmebe.client.GmebeKeybind;
import com.gmebe.client.gui.GmebeScreen;
import com.gmebe.client.gui.SessionNicks;
import com.gmebe.compat.EarsBridge;
import com.gmebe.config.GmebeConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GmebeClient implements ClientModInitializer {
	public static final String MOD_ID = "give-my-elytra-back-ears";
	public static final Logger LOGGER = LoggerFactory.getLogger("GMEBE");

	private static volatile boolean openRequested;

	/**
	 * Opens the settings screen on the next client tick. Used by the /gmebe command: the chat screen closes itself
	 * right after running a command, which would immediately close a screen opened from inside the command.
	 */
	public static void requestOpenScreen() {
		openRequested = true;
	}

	@Override
	public void onInitializeClient() {
		GmebeConfig.load();
		GmebeKeybind.register();

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> GmebeCommands.register(dispatcher));
		ClientTickEvents.END_CLIENT_TICK.register(GmebeClient::onTick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> SessionNicks.clear());

		if (EarsBridge.isEarsLoaded()) {
			EarsBridge.register();
		} else {
			LOGGER.warn("Ears is not installed - Give My Elytra Back, Ears! has nothing to do until it is.");
		}
	}

	private static void onTick(Minecraft client) {
		boolean open = openRequested;
		openRequested = false;
		while (GmebeKeybind.consumeClick()) {
			open = true;
		}
		if (open) { client.setScreenAndShow(new GmebeScreen(null)); }
	}
}
