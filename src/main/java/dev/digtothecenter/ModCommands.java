package dev.digtothecenter;

import java.util.Comparator;
import java.util.List;

import com.mojang.brigadier.arguments.LongArgumentType;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.data.TeamData;
import dev.digtothecenter.game.Travel;

final class ModCommands {
	private ModCommands() {
	}

	static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				Commands.literal("dtc")
						.then(Commands.literal("start").executes(c -> {
							Travel.toSurface(c.getSource().getPlayerOrException());
							return 1;
						}))
						.then(Commands.literal("surface").executes(c -> {
							ServerPlayer player = c.getSource().getPlayerOrException();
							if (Travel.inMine(player)) {
								Travel.toSurface(player);
							}
							return 1;
						}))
						.then(Commands.literal("leave").executes(c -> {
							Travel.leave(c.getSource().getPlayerOrException());
							return 1;
						}))
						.then(Commands.literal("stats")
								.executes(c -> stats(c.getSource(), c.getSource().getPlayerOrException()))
								.then(Commands.argument("player", EntityArgument.player())
										.executes(c -> stats(c.getSource(), EntityArgument.getPlayer(c, "player")))))
						.then(Commands.literal("top").executes(c -> top(c.getSource())))
						.then(Commands.literal("money")
								.requires(s -> s.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
								.then(Commands.argument("amount", LongArgumentType.longArg(0, 1_000_000_000L)).executes(c -> {
									ServerPlayer player = c.getSource().getPlayerOrException();
									ModData.setBalance(player, ModData.balance(player) + LongArgumentType.getLong(c, "amount"));
									return 1;
								})))
						.then(Commands.literal("reset")
								.requires(s -> s.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
								.executes(c -> reset(c.getSource())))
		));
	}

	/** Строит шахту заново; деньги и улучшения игроков остаются. */
	private static int reset(CommandSourceStack source) {
		MinecraftServer server = source.getServer();
		TeamData team = ModData.team(server);
		ModData.setTeam(server, new TeamData(-1, 0, false, team.money(), team.era(), TeamData.VERSION));
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (Travel.inMine(player)) {
				Travel.toSurface(player);
			}
		}
		source.sendSuccess(() -> Component.translatable("command.digtothecenter.reset"), true);
		return 1;
	}

	private static int stats(CommandSourceStack source, ServerPlayer player) {
		PlayerData data = ModData.get(player);
		source.sendSuccess(() -> Component.translatable("command.digtothecenter.stats",
				player.getScoreboardName(), data.level(), data.blocksMined(), data.earned(), data.tool() + 1), false);
		return 1;
	}

	/** Лидеры по заработку среди игроков в сети. */
	private static int top(CommandSourceStack source) {
		List<ServerPlayer> players = source.getServer().getPlayerList().getPlayers().stream()
				.sorted(Comparator.comparingLong((ServerPlayer p) -> ModData.get(p).earned()).reversed())
				.limit(10)
				.toList();
		source.sendSuccess(() -> Component.translatable("command.digtothecenter.top"), false);
		for (int i = 0; i < players.size(); i++) {
			ServerPlayer player = players.get(i);
			PlayerData data = ModData.get(player);
			int place = i + 1;
			source.sendSuccess(() -> Component.translatable("command.digtothecenter.top_entry",
					place, player.getScoreboardName(), data.earned(), data.level()), false);
		}
		return players.size();
	}
}
