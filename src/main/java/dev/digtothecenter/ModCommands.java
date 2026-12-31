package dev.digtothecenter;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.permissions.Permissions;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import dev.digtothecenter.core.Ore;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.data.TeamData;
import dev.digtothecenter.game.Debug;
import dev.digtothecenter.game.Travel;

final class ModCommands {
	private ModCommands() {
	}

	private static boolean operator(CommandSourceStack source) {
		return source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
	}

	static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				Commands.literal("dtc")
						.then(Commands.literal("start").executes(c -> {
							Travel.toSurface(c.getSource().getPlayerOrException());
							return 1;
						}))
						.then(Commands.literal("leave").executes(c -> {
							Travel.leave(c.getSource().getPlayerOrException());
							return 1;
						}))
						.then(Commands.literal("reset").requires(ModCommands::operator).executes(c -> reset(c.getSource())))
						.then(Commands.literal("money").requires(ModCommands::operator)
								.then(Commands.argument("amount", LongArgumentType.longArg(0, 1_000_000_000L)).executes(c -> {
									var player = c.getSource().getPlayerOrException();
									ModData.setBalance(player, ModData.balance(player) + LongArgumentType.getLong(c, "amount"));
									PlayerData data = ModData.get(player);
									for (Ore ore : Ore.values()) {
										data = data.collect(ore, 5);
									}
									ModData.set(player, data);
									return 1;
								})))
						.then(Commands.literal("debug").requires(ModCommands::operator)
								.then(Commands.literal("zone").then(Commands.argument("zone", IntegerArgumentType.integer(0, 6)).executes(c -> {
									Debug.zone(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "zone"), false);
									return 1;
								})))
								.then(Commands.literal("hall").then(Commands.argument("zone", IntegerArgumentType.integer(0, 5)).executes(c -> {
									Debug.zone(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "zone"), true);
									return 1;
								})))
								.then(Commands.literal("gear").then(Commands.argument("tool", IntegerArgumentType.integer(0, 4)).executes(c -> {
									Debug.gear(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "tool"));
									return 1;
								})))
								.then(Commands.literal("relic").executes(c -> {
									Debug.relic(c.getSource().getPlayerOrException());
									return 1;
								})))
		));
	}

	/** Новое прохождение с нуля для всех. */
	private static int reset(CommandSourceStack source) {
		MinecraftServer server = source.getServer();
		TeamData team = ModData.team(server);
		ModData.setTeam(server, team.withNextRow(-1));
		for (var player : server.getPlayerList().getPlayers()) {
			if (Travel.inMine(player)) {
				Travel.toSurface(player);
			}
		}
		source.sendSuccess(() -> Component.translatable("command.digtothecenter.reset"), true);
		return 1;
	}
}
