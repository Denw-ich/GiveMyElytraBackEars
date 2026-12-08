package com.gmebe.client.gui;

import com.gmebe.client.OnlinePlayers;
import com.gmebe.config.EarsMode;
import com.gmebe.config.ElytraMode;
import com.gmebe.config.GmebeConfig;
import com.gmebe.config.Nicks;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Settings screen built only from vanilla widgets (no GUI libraries, no custom drawing).
 *
 * Tab "General": global defaults. Tab "Players": searchable, paginated list of nicknames (configured ones,
 * ones added by hand and everybody currently online) with per-player elytra / Ears settings.
 * Every click is applied and saved immediately through GmebeConfig.
 */
public final class GmebeScreen extends Screen {
	// Unicode escapes keep the source ASCII-only.
	private static final String CHECK = "\u2714";
	private static final String DOT = "\u25CF";
	private static final String CROSS = "\u2716";
	private static final String PREV = "\u25C0";
	private static final String NEXT = "\u25B6";

	private static final int ROW_HEIGHT = 22;
	private static final int TEXT_OK = 0xFFE0E0E0;
	private static final int TEXT_BAD = 0xFFFF5555;

	private enum Tab {GENERAL, PLAYERS}

	private enum View {
		ALL, CONFIGURED, ONLINE;

		View next() {
			return values()[(ordinal() + 1) % values().length];
		}

		String langKey() {
			return "gmebe.view." + name().toLowerCase(Locale.ROOT);
		}
	}

	private record Entry(String key, String display, boolean online) {
	}

	// Remembered between openings.
	private static Tab lastTab = Tab.GENERAL;
	private static View lastView = View.ALL;

	private final Screen parent;
	private Tab tab = lastTab;
	private View view = lastView;
	private String search = "";
	private String nickInput = "";
	private int page = 0;
	private String jumpTo;

	private int panelWidth;
	private int left;
	private int rowsTop;
	private int rowsBottom;

	private EditBox searchBox;
	private EditBox addBox;
	private Button addButton;
	private Button viewButton;
	private Button prevButton;
	private Button nextButton;
	private StringWidget pageLabel;
	private final List<AbstractWidget> rowWidgets = new ArrayList<>();
	private final List<Row> rows = new ArrayList<>();

	public GmebeScreen(Screen parent) {
		super(Component.translatable("gmebe.title"));
		this.parent = parent;
	}

	@Override
	public void onClose() {
		this.minecraft.setScreenAndShow(this.parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	// ------------------------------------------------------------------ layout

	@Override
	protected void init() {
		rowWidgets.clear();
		rows.clear();

		panelWidth = Math.max(200, Math.min(420, this.width - 16));
		left = (this.width - panelWidth) / 2;

		buildHeader();
		if (tab == Tab.GENERAL) {
			buildGeneral();
		} else {
			buildPlayers();
		}
	}

	private void buildHeader() {
		MutableComponent title = this.title.copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
		addRenderableWidget(new StringWidget(left, 9, panelWidth, 10, title, this.font));

		int half = (panelWidth - 4) / 2;
		addRenderableWidget(tabButton(Tab.GENERAL, "gmebe.tab.general", left, half));
		addRenderableWidget(tabButton(Tab.PLAYERS, "gmebe.tab.players", left + half + 4, half));
	}

	private Button tabButton(Tab target, String key, int x, int w) {
		boolean selected = tab == target;
		MutableComponent label = Component.translatable(key);
		label = selected ? label.withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD) : label.withStyle(ChatFormatting.GRAY);
		return Button.builder(label, b -> {
			tab = target;
			lastTab = target;
			rebuildWidgets();
		}).bounds(x, 24, w, 20).build();
	}

	private Button doneButton(int x, int y, int w) {
		return Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(x, y, w, 20).build();
	}

	// ------------------------------------------------------------------ general tab

	private void buildGeneral() {
		GmebeConfig cfg = GmebeConfig.get();
		boolean compact = this.height < 230;
		int y = 52;

		addLabel(y, Component.translatable("gmebe.general.elytra.title").withStyle(ChatFormatting.GOLD));
		y += 12;

		int half = (panelWidth - 4) / 2;
		ElytraMode currentElytra = cfg.globalElytra();
		addRenderableWidget(Button.builder(radio(Component.translatable("gmebe.on"), currentElytra == ElytraMode.ON, ChatFormatting.GREEN), b -> {
			cfg.setGlobalElytra(ElytraMode.ON);
			rebuildWidgets();
		}).bounds(left, y, half, 20).build());
		addRenderableWidget(Button.builder(radio(Component.translatable("gmebe.off"), currentElytra == ElytraMode.OFF, ChatFormatting.RED), b -> {
			cfg.setGlobalElytra(ElytraMode.OFF);
			rebuildWidgets();
		}).bounds(left + half + 4, y, half, 20).build());
		y += 24;

		if (!compact) {
			addLabel(y, Component.translatable("gmebe.general.elytra.desc").withStyle(ChatFormatting.GRAY));
			y += 14;
		}
		y += 6;

		addLabel(y, Component.translatable("gmebe.general.ears.title").withStyle(ChatFormatting.GOLD));
		y += 12;

		EarsMode currentEars = cfg.globalEars();
		for (EarsMode mode : EarsMode.concrete()) {
			addRenderableWidget(Button.builder(radio(Component.translatable(mode.langKey()), currentEars == mode, ChatFormatting.GREEN), b -> {
				cfg.setGlobalEars(mode);
				rebuildWidgets();
			}).bounds(left, y, panelWidth, 20).build());
			y += 22;
		}

		if (!compact) {
			addLabel(y + 2, Component.translatable("gmebe.general.ears.desc").withStyle(ChatFormatting.GRAY));
			addLabel(this.height - 40, Component.translatable("gmebe.footer.autosave").withStyle(ChatFormatting.DARK_GRAY));
		}

		int doneWidth = Math.min(200, panelWidth);
		addRenderableWidget(doneButton((this.width - doneWidth) / 2, this.height - 26, doneWidth));
	}

	private void addLabel(int y, Component text) {
		addRenderableWidget(new StringWidget(left, y, panelWidth, 10, text, this.font));
	}

	private static MutableComponent radio(Component label, boolean selected, ChatFormatting selectedColor) {
		if (selected) {
			return Component.literal(CHECK + " ").withStyle(selectedColor).append(label.copy().withStyle(ChatFormatting.WHITE));
		}
		return Component.literal("   ").append(label.copy().withStyle(ChatFormatting.GRAY));
	}

	// ------------------------------------------------------------------ players tab

	private void buildPlayers() {
		int buttonWidth = Math.min(112, panelWidth / 3);
		int fieldWidth = panelWidth - buttonWidth - 4;
		int y = 50;

		searchBox = new EditBox(this.font, left, y, fieldWidth, 18, Component.translatable("gmebe.players.search"));
		searchBox.setMaxLength(32);
		searchBox.setHint(Component.translatable("gmebe.players.search").withStyle(ChatFormatting.DARK_GRAY));
		searchBox.setValue(search);
		addRenderableWidget(searchBox);

		viewButton = Button.builder(viewLabel(), b -> {
			view = view.next();
			lastView = view;
			page = 0;
			b.setMessage(viewLabel());
			layoutRows();
		}).bounds(left + fieldWidth + 4, y - 1, buttonWidth, 20).build();
		addRenderableWidget(viewButton);

		y += 24;
		addBox = new EditBox(this.font, left, y, fieldWidth, 18, Component.translatable("gmebe.players.add_hint"));
		addBox.setMaxLength(Nicks.MAX_LENGTH);
		addBox.setHint(Component.translatable("gmebe.players.add_hint").withStyle(ChatFormatting.DARK_GRAY));
		addBox.setValue(nickInput);
		addRenderableWidget(addBox);

		addButton = Button.builder(Component.translatable("gmebe.players.add"), b -> addTypedNick())
				.bounds(left + fieldWidth + 4, y - 1, buttonWidth, 20).build();
		addRenderableWidget(addButton);
		updateAddState();

		rowsTop = y + 26;
		rowsBottom = this.height - 30;

		// Footer: pagination on the left, "Done" on the right.
		int footerY = this.height - 24;
		int doneWidth = Math.min(100, panelWidth / 3);
		prevButton = Button.builder(Component.literal(PREV), b -> {
			page--;
			layoutRows();
		}).bounds(left, footerY, 20, 20).build();
		nextButton = Button.builder(Component.literal(NEXT), b -> {
			page++;
			layoutRows();
		}).bounds(left + 24, footerY, 20, 20).build();
		addRenderableWidget(prevButton);
		addRenderableWidget(nextButton);

		int labelX = left + 48;
		int labelWidth = panelWidth - 48 - doneWidth - 4;
		pageLabel = new StringWidget(labelX, footerY + 5, labelWidth, 10, Component.empty(), this.font);
		addRenderableWidget(pageLabel);
		addRenderableWidget(doneButton(left + panelWidth - doneWidth, footerY, doneWidth));

		// Responders are attached last: setValue above must not trigger a layout before the widgets exist.
		searchBox.setResponder(text -> {
			search = text;
			page = 0;
			layoutRows();
		});
		addBox.setResponder(text -> {
			nickInput = text;
			updateAddState();
		});

		layoutRows();
	}

	private Component viewLabel() {
		return Component.translatable("gmebe.players.view", Component.translatable(view.langKey()));
	}

	private void updateAddState() {
		boolean empty = nickInput.isEmpty();
		boolean valid = Nicks.normalize(nickInput) != null;
		if (addButton != null) {
			addButton.active = valid;
		}
		if (addBox != null) {
			addBox.setTextColor(empty || valid ? TEXT_OK : TEXT_BAD);
		}
	}

	private void addTypedNick() {
		String key = Nicks.normalize(addBox.getValue());
		if (key == null) {
			return;
		}
		SessionNicks.add(key);
		jumpTo = key;

		// Make sure the new nickname is visible in the list.
		if (view == View.ONLINE && !OnlinePlayers.byKey().containsKey(key)) {
			view = View.ALL;
			lastView = view;
			viewButton.setMessage(viewLabel());
		}
		search = "";
		searchBox.setValue("");   // triggers layoutRows through the responder
		nickInput = "";
		addBox.setValue("");
		layoutRows();
	}

	// ------------------------------------------------------------------ rows

	private List<Entry> entries() {
		GmebeConfig cfg = GmebeConfig.get();
		Map<String, String> online = OnlinePlayers.byKey();
		Map<String, Entry> map = new LinkedHashMap<>();

		if (view != View.ONLINE) {
			Set<String> known = new TreeSet<>(cfg.configuredNicks());
			known.addAll(SessionNicks.all());
			for (String key : known) {
				map.put(key, new Entry(key, online.getOrDefault(key, key), online.containsKey(key)));
			}
		}
		if (view != View.CONFIGURED) {
			for (Map.Entry<String, String> e : online.entrySet()) {
				map.putIfAbsent(e.getKey(), new Entry(e.getKey(), e.getValue(), true));
			}
		}

		String query = search.trim().toLowerCase(Locale.ROOT);
		List<Entry> list = new ArrayList<>();
		for (Entry e : map.values()) {
			if (query.isEmpty() || e.key().contains(query)) {
				list.add(e);
			}
		}
		// Players with their own rule first, then players who are online, then alphabetical.
		list.sort(Comparator.<Entry, Boolean>comparing(e -> !cfg.hasPlayer(e.key()))
				.thenComparing(e -> !e.online())
				.thenComparing(Entry::key));
		return list;
	}

	private int perPage() {
		return Math.max(1, (rowsBottom - rowsTop) / ROW_HEIGHT);
	}

	/** Rebuilds only the list rows and the pagination, keeping text fields (and their focus) untouched. */
	private void layoutRows() {
		if (pageLabel == null) {
			return;
		}
		for (AbstractWidget widget : rowWidgets) {
			removeWidget(widget);
		}
		rowWidgets.clear();
		rows.clear();

		List<Entry> all = entries();
		int perPage = perPage();
		int pages = Math.max(1, (all.size() + perPage - 1) / perPage);

		if (jumpTo != null) {
			for (int i = 0; i < all.size(); i++) {
				if (all.get(i).key().equals(jumpTo)) {
					page = i / perPage;
					break;
				}
			}
			jumpTo = null;
		}
		page = Math.max(0, Math.min(page, pages - 1));

		int start = page * perPage;
		for (int i = 0; i < perPage && start + i < all.size(); i++) {
			addRow(all.get(start + i), rowsTop + i * ROW_HEIGHT);
		}

		if (all.isEmpty()) {
			StringWidget empty = new StringWidget(left, rowsTop + 8, panelWidth, 10,
					Component.translatable("gmebe.players.empty").withStyle(ChatFormatting.GRAY), this.font);
			addRenderableWidget(empty);
			rowWidgets.add(empty);
		}

		prevButton.active = page > 0;
		nextButton.active = page < pages - 1;
		pageLabel.setMessage(Component.translatable("gmebe.players.page", page + 1, pages, all.size()).withStyle(ChatFormatting.GRAY));
	}

	private void addRow(Entry entry, int y) {
		int gap = 3;
		int resetWidth = 20;
		int elytraWidth = Math.max(46, panelWidth / 6);
		int earsWidth = Math.max(70, panelWidth / 4);
		int nameWidth = panelWidth - elytraWidth - earsWidth - resetWidth - gap * 3;

		MutableComponent name = Component.literal(DOT + " ").withStyle(entry.online() ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY);
		int available = Math.max(8, nameWidth - 4 - this.font.width(name));
		name.append(Component.literal(this.font.plainSubstrByWidth(entry.display(), available)).withStyle(ChatFormatting.WHITE));

		StringWidget label = new StringWidget(left + 2, y + 6, nameWidth - 2, 10, name, this.font);
		addRenderableWidget(label);
		rowWidgets.add(label);

		Row row = new Row(entry.key(), y,
				left + nameWidth + gap, elytraWidth,
				left + nameWidth + gap + elytraWidth + gap, earsWidth,
				left + panelWidth - resetWidth, resetWidth);
		for (AbstractWidget widget : row.widgets()) {
			addRenderableWidget(widget);
			rowWidgets.add(widget);
		}
		rows.add(row);
		row.refresh();
	}

	/** One list row. Owns its three buttons and keeps their labels in sync with the config. */
	private final class Row {
		private final String key;
		private final Button elytra;
		private final Button ears;
		private final Button reset;

		Row(String key, int y, int elytraX, int elytraW, int earsX, int earsW, int resetX, int resetW) {
			this.key = key;

			this.elytra = Button.builder(Component.empty(), b -> {
				GmebeConfig cfg = GmebeConfig.get();
				cfg.setPlayerElytra(key, cfg.playerElytra(key).next());
				refresh();
			}).bounds(elytraX, y, elytraW, 20).build();

			this.ears = Button.builder(Component.empty(), b -> {
				GmebeConfig cfg = GmebeConfig.get();
				cfg.setPlayerEars(key, cfg.playerEars(key).next());
				refresh();
			}).bounds(earsX, y, earsW, 20).build();

			this.reset = Button.builder(Component.literal(CROSS).withStyle(ChatFormatting.RED), b -> {
				GmebeConfig.get().resetPlayer(key);
				SessionNicks.remove(key);
				layoutRows();   // the row may disappear from the list (offline + nothing stored)
			}).bounds(resetX, y, resetW, 20).build();
		}

		List<AbstractWidget> widgets() {
			return List.of(elytra, ears, reset);
		}

		void refresh() {
			GmebeConfig cfg = GmebeConfig.get();
			ElytraMode e = cfg.playerElytra(key);
			EarsMode m = cfg.playerEars(key);

			elytra.setMessage(elytraLabel(e));
			elytra.setTooltip(Tooltip.create(Component.translatable("gmebe.players.elytra.tooltip")));

			ears.setMessage(earsLabel(m));
			MutableComponent tip = Component.translatable("gmebe.players.ears.tooltip");
			if (m.isConcrete()) {
				tip.append("\n").append(Component.translatable(m.langKey()).withStyle(ChatFormatting.GRAY));
			}
			ears.setTooltip(Tooltip.create(tip));

			reset.setTooltip(Tooltip.create(Component.translatable("gmebe.players.reset")));
			reset.active = cfg.hasPlayer(key) || SessionNicks.all().contains(key);
		}
	}

	private static MutableComponent elytraLabel(ElytraMode mode) {
		return switch (mode) {
			case DEFAULT -> Component.translatable("gmebe.default.short").withStyle(ChatFormatting.GRAY);
			case ON -> Component.translatable("gmebe.on").withStyle(ChatFormatting.GREEN);
			case OFF -> Component.translatable("gmebe.off").withStyle(ChatFormatting.RED);
		};
	}

	private static MutableComponent earsLabel(EarsMode mode) {
		ChatFormatting color = switch (mode) {
			case DEFAULT -> ChatFormatting.GRAY;
			case KEEP_ALL -> ChatFormatting.AQUA;
			case KEEP_EARS_TAIL -> ChatFormatting.GREEN;
			case HIDE_ALL -> ChatFormatting.RED;
		};
		return Component.translatable(mode.shortLangKey()).withStyle(color);
	}
}
