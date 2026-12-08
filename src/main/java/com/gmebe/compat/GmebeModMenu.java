package com.gmebe.compat;

import com.gmebe.client.gui.GmebeScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Optional Mod Menu integration. Fabric only loads this entrypoint when Mod Menu itself is installed. */
public final class GmebeModMenu implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return GmebeScreen::new;
	}
}
