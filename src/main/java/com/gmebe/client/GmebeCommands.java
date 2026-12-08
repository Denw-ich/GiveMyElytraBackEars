package com.gmebe.client;

import com.gmebe.GmebeClient;
import com.gmebe.compat.EarsBridge;
import com.gmebe.config.EarsMode;
import com.gmebe.config.ElytraMode;
import com.gmebe.config.GmebeConfig;
import com.gmebe.config.Nicks;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/**
 * Client-side /gmebe command. Everything it changes is applied immediately and saved by GmebeConfig.
 *
 * <pre>
 * /gmebe                                   open the settings screen
 * /gmebe status | list | reload
 * /gmebe global elytra on|off
 * /gmebe global ears all|ears_tail|hide
 * /gmebe player NICK                       show the effective settings
 * /gmebe player NICK elytra default|on|off
 * /gmebe player NICK ears default|all|ears_tail|hide
 * /gmebe player NICK reset
 * </pre>
 */
public final class GmebeCommands {
	private static final SuggestionProvider<FabricClientCommandSource> NICK_SUGGESTIONS =
			(ctx, builder) -> SharedSuggestionProvider.suggest(OnlinePlayers.names(), builder);

	private GmebeCommands() {
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> lit(String name) {
		return LiteralArgumentBuilder.<FabricClientCommandSource>literal(name);
	}

	public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		LiteralArgumentBuilder<FabricClientCommandSource> root = lit("gmebe");
		root.executes(ctx -> {
			GmebeClient.requestOpenScreen();
			return 1;
		});
		root.then(lit("gui").executes(ctx -> {
			GmebeClient.requestOpenScreen();
			return 1;
		}));
		root.then(lit("status").executes(GmebeCommands::status));
		root.then(lit("list").executes(GmebeCommands::list));
		root.then(lit("reload").executes(ctx -> {
			GmebeConfig.load();
			ctx.getSource().sendFeedback(Component.translatable("gmebe.cmd.reloaded").withStyle(ChatFormatting.GREEN));
			return 1;
		}));

		// ---- global
		LiteralArgumentBuilder<FabricClientCommandSource> global = lit("global");
		LiteralArgumentBuilder<FabricClientCommandSource> gElytra = lit("elytra");
		for (ElytraMode mode : new ElytraMode[]{ElytraMode.ON, ElytraMode.OFF}) {
			gElytra.then(lit(mode.name().toLowerCase(Locale.ROOT)).executes(ctx -> {
				GmebeConfig.get().setGlobalElytra(mode);
				ctx.getSource().sendFeedback(Component.translatable("gmebe.cmd.global.elytra", Component.translatable(mode.langKey())));
				return 1;
			}));
		}
		LiteralArgumentBuilder<FabricClientCommandSource> gEars = lit("ears");
		for (EarsMode mode : EarsMode.concrete()) {
			gEars.then(lit(earsWord(mode)).executes(ctx -> {
				GmebeConfig.get().setGlobalEars(mode);
				ctx.getSource().sendFeedback(Component.translatable("gmebe.cmd.global.ears", Component.translatable(mode.langKey())));
				return 1;
			}));
		}
		root.then(global.then(gElytra).then(gEars));

		// ---- player
		RequiredArgumentBuilder<FabricClientCommandSource, String> nick =
				RequiredArgumentBuilder.<FabricClientCommandSource, String>argument("nick", StringArgumentType.word())
						.suggests(NICK_SUGGESTIONS)
						.executes(GmebeCommands::showPlayer);

		LiteralArgumentBuilder<FabricClientCommandSource> pElytra = lit("elytra");
		for (ElytraMode mode : ElytraMode.values()) {
			pElytra.then(lit(mode.name().toLowerCase(Locale.ROOT)).executes(ctx -> {
				String name = StringArgumentType.getString(ctx, "nick");
				if (!validNick(ctx, name)) {
					return 0;
				}
				GmebeConfig.get().setPlayerElytra(name, mode);
				ctx.getSource().sendFeedback(Component.translatable("gmebe.cmd.player.elytra", name, Component.translatable(mode.langKey())));
				return 1;
			}));
		}
		LiteralArgumentBuilder<FabricClientCommandSource> pEars = lit("ears");
		for (EarsMode mode : EarsMode.values()) {
			pEars.then(lit(earsWord(mode)).executes(ctx -> {
				String name = StringArgumentType.getString(ctx, "nick");
				if (!validNick(ctx, name)) {
					return 0;
				}
				GmebeConfig.get().setPlayerEars(name, mode);
				ctx.getSource().sendFeedback(Component.translatable("gmebe.cmd.player.ears", name, Component.translatable(mode.langKey())));
				return 1;
			}));
		}
		LiteralArgumentBuilder<FabricClientCommandSource> pReset = lit("reset").executes(ctx -> {
			String name = StringArgumentType.getString(ctx, "nick");
			if (!validNick(ctx, name)) {
				return 0;
			}
			boolean removed = GmebeConfig.get().resetPlayer(name);
			ctx.getSource().sendFeedback(Component.translatable(removed ? "gmebe.cmd.player.reset" : "gmebe.cmd.player.nothing", name));
			return 1;
		});
		root.then(lit("player").then(nick.then(pElytra).then(pEars).then(pReset)));

		dispatcher.register(root);
	}

	private static String earsWord(EarsMode mode) {
		return switch (mode) {
			case DEFAULT -> "default";
			case KEEP_ALL -> "all";
			case KEEP_EARS_TAIL -> "ears_tail";
			case HIDE_ALL -> "hide";
		};
	}

	private static boolean validNick(CommandContext<FabricClientCommandSource> ctx, String name) {
		if (Nicks.normalize(name) == null) {
			ctx.getSource().sendFeedback(Component.translatable("gmebe.cmd.bad_nick").withStyle(ChatFormatting.RED));
			return false;
		}
		return true;
	}

	private static int showPlayer(CommandContext<FabricClientCommandSource> ctx) {
		String name = StringArgumentType.getString(ctx, "nick");
		if (!validNick(ctx, name)) {
			return 0;
		}
		GmebeConfig cfg = GmebeConfig.get();
		GmebeConfig.Resolved r = cfg.resolve(name);
		ctx.getSource().sendFeedback(Component.translatable("gmebe.cmd.player.show", name,
				Component.translatable(cfg.playerElytra(name).langKey()),
				Component.translatable(cfg.playerEars(name).langKey()),
				Component.translatable(r.elytraVisible() ? ElytraMode.ON.langKey() : ElytraMode.OFF.langKey()),
				Component.translatable(r.earsMode().langKey())));
		return 1;
	}

	private static int list(CommandContext<FabricClientCommandSource> ctx) {
		GmebeConfig cfg = GmebeConfig.get();
		List<String> nicks = cfg.configuredNicks();
		if (nicks.isEmpty()) {
			ctx.getSource().sendFeedback(Component.translatable("gmebe.cmd.list.empty"));
			return 1;
		}
		ctx.getSource().sendFeedback(Component.translatable("gmebe.cmd.list.header", nicks.size()).withStyle(ChatFormatting.GOLD));
		for (String n : nicks) {
			ctx.getSource().sendFeedback(Component.literal(" - " + n + ": ")
					.append(Component.translatable(cfg.playerElytra(n).langKey()))
					.append(" / ")
					.append(Component.translatable(cfg.playerEars(n).shortLangKey())));
		}
		return 1;
	}

	private static int status(CommandContext<FabricClientCommandSource> ctx) {
		GmebeConfig cfg = GmebeConfig.get();
		FabricClientCommandSource src = ctx.getSource();
		src.sendFeedback(Component.translatable("gmebe.cmd.status.header").withStyle(ChatFormatting.GOLD));
		src.sendFeedback(Component.translatable("gmebe.cmd.status.global",
				Component.translatable(cfg.globalElytra().langKey()),
				Component.translatable(cfg.globalEars().langKey())));
		src.sendFeedback(Component.translatable("gmebe.cmd.status.players", cfg.playerCount()));
		src.sendFeedback(Component.translatable("gmebe.cmd.status.ears", yesNo(EarsBridge.isEarsLoaded())));
		src.sendFeedback(Component.translatable("gmebe.cmd.status.inhibitor", yesNo(EarsBridge.isInhibitorRegistered())));
		src.sendFeedback(Component.translatable("gmebe.cmd.status.patch", yesNo(EarsBridge.isElytraPatchActive())));
		return 1;
	}

	private static Component yesNo(boolean value) {
		return Component.translatable(value ? "gmebe.yes" : "gmebe.no").withStyle(value ? ChatFormatting.GREEN : ChatFormatting.RED);
	}
}
