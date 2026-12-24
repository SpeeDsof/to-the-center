package dev.digtothecenter;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

import dev.digtothecenter.core.Depth;
import dev.digtothecenter.core.Layer;
import dev.digtothecenter.core.PlayerProgress;
import dev.digtothecenter.data.ModAttachments;

/** Вся выдача прогресса происходит только на сервере. */
final class MiningHandler {
	private static int ticks;

	private MiningHandler() {
	}

	static void register() {
		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
			if (player instanceof ServerPlayer serverPlayer && counts(serverPlayer, world, pos, state)) {
				PlayerProgress before = ModAttachments.get(serverPlayer);
				PlayerProgress after = before.recordBlock(Layer.atDepth(Depth.fromY(pos.getY())));
				ModAttachments.set(serverPlayer, after);
				if (after.level() > before.level()) {
					announceLevel(serverPlayer, after.level());
				}
			}
		});

		// Рекорд глубины проверяется раз в секунду.
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (++ticks % 20 != 0) {
				return;
			}
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.level().dimension() != Level.OVERWORLD || player.isCreative() || player.isSpectator()) {
					continue;
				}
				PlayerProgress before = ModAttachments.get(player);
				PlayerProgress after = before.recordDepth(Depth.fromY(player.getY()));
				if (after != before) {
					ModAttachments.set(player, after);
				}
			}
		});
	}

	private static boolean counts(ServerPlayer player, Level world, BlockPos pos, BlockState state) {
		return world.dimension() == Level.OVERWORLD
				&& !player.isCreative()
				&& !player.isSpectator()
				&& state.getDestroySpeed(world, pos) > 0
				&& (state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL));
	}

	private static void announceLevel(ServerPlayer player, int level) {
		player.displayClientMessage(Component.translatable("message.digtothecenter.level_up", level), true);
		player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.75F, 1.0F);
	}
}
