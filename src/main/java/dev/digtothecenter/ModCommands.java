package dev.digtothecenter;

import java.util.Comparator;
import java.util.List;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import dev.digtothecenter.core.PlayerProgress;
import dev.digtothecenter.data.ModAttachments;

final class ModCommands {
	private ModCommands() {
	}

	static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				Commands.literal("dtc")
						.then(Commands.literal("stats")
								.executes(context -> stats(context, context.getSource().getPlayerOrException()))
								.then(Commands.argument("player", EntityArgument.player())
										.executes(context -> stats(context, EntityArgument.getPlayer(context, "player")))))
						.then(Commands.literal("top").executes(ModCommands::top))
		));
	}

	private static int stats(CommandContext<CommandSourceStack> context, ServerPlayer player) throws CommandSyntaxException {
		PlayerProgress progress = ModAttachments.get(player);
		context.getSource().sendSuccess(() -> Component.translatable("command.digtothecenter.stats",
				player.getScoreboardName(), progress.level(), progress.blocksMined(), progress.maxDepth(),
				progress.upgradePoints()), false);
		return 1;
	}

	/** Таблица лидеров по глубине среди игроков в сети. */
	private static int top(CommandContext<CommandSourceStack> context) {
		List<ServerPlayer> players = context.getSource().getServer().getPlayerList().getPlayers().stream()
				.sorted(Comparator.comparingInt((ServerPlayer p) -> ModAttachments.get(p).maxDepth()).reversed())
				.limit(10)
				.toList();
		context.getSource().sendSuccess(() -> Component.translatable("command.digtothecenter.top"), false);
		for (int i = 0; i < players.size(); i++) {
			ServerPlayer player = players.get(i);
			PlayerProgress progress = ModAttachments.get(player);
			int place = i + 1;
			context.getSource().sendSuccess(() -> Component.translatable("command.digtothecenter.top_entry",
					place, player.getScoreboardName(), progress.maxDepth(), progress.level()), false);
		}
		return players.size();
	}
}
