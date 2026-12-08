package com.gmebe.config;

import com.gmebe.GmebeClient;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * config/give-my-elytra-back-ears.json
 *
 * <pre>
 * {
 *   "elytra": "ON",
 *   "ears": "KEEP_EARS_TAIL",
 *   "players": {
 *     "nick": { "elytra": "OFF", "ears": "HIDE_ALL" }
 *   }
 * }
 * </pre>
 *
 * Only two global values and the players map are stored. A player entry whose two values are both DEFAULT
 * is removed automatically, and a DEFAULT value inside an entry is simply not written.
 */
public final class GmebeConfig {
	public static final String FILE_NAME = "give-my-elytra-back-ears.json";

	public static final ElytraMode DEFAULT_ELYTRA = ElytraMode.ON;
	public static final EarsMode DEFAULT_EARS = EarsMode.KEEP_EARS_TAIL;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private static volatile GmebeConfig instance;

	/** Result of resolving the effective settings for one nickname. */
	public record Resolved(boolean elytraVisible, EarsMode earsMode) {
	}

	/** On-disk shape of one player entry. Null fields are not written. */
	private static final class PlayerModel {
		ElytraMode elytra;
		EarsMode ears;
	}

	/** On-disk shape of the whole file. Field order == key order in the file. */
	private static final class FileModel {
		ElytraMode elytra;
		EarsMode ears;
		Map<String, PlayerModel> players;
	}

	/** In-memory per-player rule. */
	private static final class Rule {
		ElytraMode elytra = ElytraMode.DEFAULT;
		EarsMode ears = EarsMode.DEFAULT;

		boolean isDefault() {
			return elytra == ElytraMode.DEFAULT && ears == EarsMode.DEFAULT;
		}
	}

	private final Path file;
	private ElytraMode elytra = DEFAULT_ELYTRA;
	private EarsMode ears = DEFAULT_EARS;
	private final Map<String, Rule> players = new TreeMap<>();

	private GmebeConfig(Path file) {
		this.file = file;
	}

	// ------------------------------------------------------------------ lifecycle

	public static GmebeConfig get() {
		GmebeConfig c = instance;
		if (c == null) {
			synchronized (GmebeConfig.class) {
				c = instance;
				if (c == null) {
					c = load();
				}
			}
		}
		return c;
	}

	/** (Re)loads the config from disk and makes it the active one. */
	public static GmebeConfig load() {
		return load(FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME));
	}

	public static GmebeConfig load(Path path) {
		GmebeConfig c = new GmebeConfig(path);
		boolean dirty = false;

		if (Files.isRegularFile(path)) {
			try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				FileModel model = GSON.fromJson(reader, FileModel.class);
				dirty = model == null || c.apply(model);
			} catch (IOException | JsonParseException e) {
				GmebeClient.LOGGER.error("Could not read {} - keeping the broken file as .broken and using defaults", path, e);
				backupBroken(path);
				dirty = true;
			}
		} else {
			dirty = true;
		}

		if (dirty) {
			c.save();
		}
		instance = c;
		return c;
	}

	private static void backupBroken(Path path) {
		try {
			Files.move(path, path.resolveSibling(path.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			GmebeClient.LOGGER.warn("Could not back up the broken config", e);
		}
	}

	/** @return true if the loaded data had to be corrected (and should be written back) */
	private boolean apply(FileModel m) {
		boolean dirty = false;

		if (m.elytra == ElytraMode.ON || m.elytra == ElytraMode.OFF) {
			elytra = m.elytra;
		} else {
			elytra = DEFAULT_ELYTRA;
			dirty = true;
		}

		if (m.ears != null && m.ears.isConcrete()) {
			ears = m.ears;
		} else {
			ears = DEFAULT_EARS;
			dirty = true;
		}

		if (m.players == null) {
			return true;
		}
		for (Map.Entry<String, PlayerModel> e : m.players.entrySet()) {
			String key = Nicks.normalize(e.getKey());
			PlayerModel pm = e.getValue();
			if (key == null || pm == null) {
				dirty = true;
				continue;
			}
			if (!key.equals(e.getKey())) {
				dirty = true;
			}
			Rule rule = new Rule();
			rule.elytra = pm.elytra == null ? ElytraMode.DEFAULT : pm.elytra;
			rule.ears = pm.ears == null ? EarsMode.DEFAULT : pm.ears;
			if (rule.isDefault()) {
				dirty = true;
				continue;
			}
			players.put(key, rule);
		}
		return dirty;
	}

	/** Writes the file (atomically). Prunes players whose settings are all DEFAULT first. */
	public synchronized void save() {
		pruneDefaults();

		FileModel m = new FileModel();
		m.elytra = elytra;
		m.ears = ears;
		m.players = new TreeMap<>();
		for (Map.Entry<String, Rule> e : players.entrySet()) {
			PlayerModel pm = new PlayerModel();
			pm.elytra = e.getValue().elytra == ElytraMode.DEFAULT ? null : e.getValue().elytra;
			pm.ears = e.getValue().ears == EarsMode.DEFAULT ? null : e.getValue().ears;
			m.players.put(e.getKey(), pm);
		}

		Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
		try {
			Path parent = file.getParent();
			if (parent != null) {
				Files.createDirectories(parent);
			}
			Files.writeString(tmp, GSON.toJson(m) + System.lineSeparator(), StandardCharsets.UTF_8);
			try {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			GmebeClient.LOGGER.error("Could not save {}", file, e);
		}
	}

	private void pruneDefaults() {
		Iterator<Rule> it = players.values().iterator();
		while (it.hasNext()) {
			if (it.next().isDefault()) {
				it.remove();
			}
		}
	}

	// ------------------------------------------------------------------ globals

	public synchronized ElytraMode globalElytra() {
		return elytra;
	}

	public synchronized EarsMode globalEars() {
		return ears;
	}

	public synchronized void setGlobalElytra(ElytraMode mode) {
		if (mode == null || !mode.isConcrete() || mode == elytra) {
			return;
		}
		elytra = mode;
		save();
	}

	public synchronized void setGlobalEars(EarsMode mode) {
		if (mode == null || !mode.isConcrete() || mode == ears) {
			return;
		}
		ears = mode;
		save();
	}

	// ------------------------------------------------------------------ players

	public synchronized boolean hasPlayer(String nick) {
		String key = Nicks.normalize(nick);
		return key != null && players.containsKey(key);
	}

	public synchronized ElytraMode playerElytra(String nick) {
		Rule r = players.get(Nicks.normalize(nick));
		return r == null ? ElytraMode.DEFAULT : r.elytra;
	}

	public synchronized EarsMode playerEars(String nick) {
		Rule r = players.get(Nicks.normalize(nick));
		return r == null ? EarsMode.DEFAULT : r.ears;
	}

	public synchronized void setPlayerElytra(String nick, ElytraMode mode) {
		String key = Nicks.normalize(nick);
		if (key == null || mode == null) {
			return;
		}
		Rule r = players.get(key);
		if (r == null) {
			if (mode == ElytraMode.DEFAULT) {
				return;
			}
			r = new Rule();
			players.put(key, r);
		} else if (r.elytra == mode) {
			return;
		}
		r.elytra = mode;
		save(); // drops the entry if both values are DEFAULT now
	}

	public synchronized void setPlayerEars(String nick, EarsMode mode) {
		String key = Nicks.normalize(nick);
		if (key == null || mode == null) {
			return;
		}
		Rule r = players.get(key);
		if (r == null) {
			if (mode == EarsMode.DEFAULT) {
				return;
			}
			r = new Rule();
			players.put(key, r);
		} else if (r.ears == mode) {
			return;
		}
		r.ears = mode;
		save(); // drops the entry if both values are DEFAULT now
	}

	/** @return true if an entry existed and was removed */
	public synchronized boolean resetPlayer(String nick) {
		String key = Nicks.normalize(nick);
		if (key == null || players.remove(key) == null) {
			return false;
		}
		save();
		return true;
	}

	/** Sorted snapshot of all nicknames that currently have a stored rule. */
	public synchronized List<String> configuredNicks() {
		return new ArrayList<>(players.keySet());
	}

	public synchronized int playerCount() {
		return players.size();
	}

	// ------------------------------------------------------------------ resolution

	/** Effective settings for a nickname: its own rule where set, the global values otherwise. */
	public synchronized Resolved resolve(String nick) {
		String norm = Nicks.normalize(nick); Rule r = norm == null ? null : players.get(norm);

		ElytraMode e = r != null && r.elytra.isConcrete() ? r.elytra : elytra;
		EarsMode m = r != null && r.ears.isConcrete() ? r.ears : ears;
		return new Resolved(e == ElytraMode.ON, m);
	}
}
