package com.gmebe.client;

import com.gmebe.config.Nicks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Players currently listed in the server's tab list. */
public final class OnlinePlayers {
	private OnlinePlayers() {
	}

	/** @return lower-case key -> real nickname, in tab list order */
	public static Map<String, String> byKey() {
		Map<String, String> result = new LinkedHashMap<>();
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		if (connection == null) {
			return result;
		}
		for (PlayerInfo info : connection.getOnlinePlayers()) {
			String name = info.getProfile().name();
			String key = Nicks.normalize(name);
			if (key != null) {
				result.putIfAbsent(key, name);
			}
		}
		return result;
	}

	public static List<String> names() {
		return new ArrayList<>(byKey().values());
	}
}
