package dev.digtothecenter.game;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;

import dev.digtothecenter.content.MineBlock;
import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Combo;
import dev.digtothecenter.core.Find;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.Skill;
import dev.digtothecenter.data.ModData;

/** Комбо игроков и случайные события в шахте. Живут только пока работает сервер. */
final class Bonuses {
	private static final int EVENT_EVERY = 20 * 150;
	private static final int RUSH_LENGTH = 20 * 30;
	private static final Map<UUID, Combo> COMBOS = new HashMap<>();
	private static MinecraftServer owner;
	private static int untilEvent = EVENT_EVERY;
	private static int rushLeft;

	private Bonuses() {
	}

	/** Новый мир в той же игре начинает с чистого листа. */
	private static void bind(MinecraftServer server) {
		if (owner != server) {
			owner = server;
			COMBOS.clear();
			untilEvent = EVENT_EVERY;
			rushLeft = 0;
		}
	}

	static void tick(MinecraftServer server) {
		bind(server);
		if (rushLeft > 0) {
			rushLeft--;
			return;
		}
		List<ServerPlayer> miners = server.getPlayerList().getPlayers().stream()
				.filter(p -> Travel.inMine(p) && !p.isSpectator()).toList();
		if (miners.isEmpty() || --untilEvent > 0) {
			return;
		}
		untilEvent = EVENT_EVERY;
		// События происходят под землёй; если все в лагере — только лихорадка.
		List<ServerPlayer> below = miners.stream().filter(p -> {
			int depth = Shaft.depthOf(p.getY());
			return depth > 3 && depth < Shaft.MINE_ROWS - 8;
		}).toList();
		RandomSource random = miners.getFirst().getRandom();
		ServerPlayer lucky = below.isEmpty() ? null : below.get(random.nextInt(below.size()));
		int kind = lucky == null ? 0 : random.nextInt(4);
		switch (kind) {
			case 1 -> vein(lucky, random);
			case 2 -> caveIn(lucky);
			case 3 -> relic(lucky, random);
			default -> rush(miners);
		}
	}

	private static void rush(List<ServerPlayer> miners) {
		rushLeft = RUSH_LENGTH;
		for (ServerPlayer player : miners) {
			announce(player, "rush", 0xFFFFD447);
		}
	}

	private static void announce(ServerPlayer player, String id, int color) {
		Progression.toast(player, Component.translatable("event.digtothecenter." + id),
				Component.translatable("event.digtothecenter." + id + ".desc"), color);
		player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.6F);
	}

	/** Под игроком прорастают кристаллы. */
	private static void vein(ServerPlayer player, RandomSource random) {
		for (int i = 0; i < 14; i++) {
			replace(player, random.nextInt(5) - 2, 2 + random.nextInt(4), random.nextInt(5) - 2, ModContent.FINDS.get(Find.CRYSTAL));
		}
		announce(player, "vein", 0xFF5AE1EB);
	}

	private static void relic(ServerPlayer player, RandomSource random) {
		replace(player, random.nextInt(5) - 2, 5 + random.nextInt(4), random.nextInt(5) - 2, ModContent.FINDS.get(Find.RELIC));
		announce(player, "relic", 0xFFC78BFF);
	}

	private static void replace(ServerPlayer player, int dx, int down, int dz, Block block) {
		ServerLevel level = player.level();
		BlockPos pos = player.blockPosition().offset(dx, -down, dz);
		if (Shaft.isMineable(pos.getX(), pos.getY(), pos.getZ())
				&& level.getBlockState(pos).getBlock() instanceof MineBlock) {
			level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** Обвал: три секунды на то, чтобы отойти из отмеченного круга. */
	private static void caveIn(ServerPlayer player) {
		ServerLevel level = player.level();
		double x = player.getX();
		double y = player.getY();
		double z = player.getZ();
		announce(player, "cave_in", 0xFFFF5050);
		Effects.later(60, age -> {
			for (int i = 0; i < 16; i++) {
				double angle = i * Math.PI / 8;
				level.sendParticles(ParticleTypes.FLAME, x + Math.cos(angle) * 2.5, y + 0.2, z + Math.sin(angle) * 2.5, 1, 0, 0, 0, 0);
			}
			level.sendParticles(ParticleTypes.ASH, x, y + 3, z, 12, 1.5, 0.5, 1.5, 0);
		}, () -> {
			level.sendParticles(ParticleTypes.EXPLOSION, x, y + 1, z, 12, 1.5, 1.0, 1.5, 0);
			level.playSound(null, BlockPos.containing(x, y, z), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.0F, 0.6F);
			for (ServerPlayer p : level.players()) {
				if (p.position().distanceToSqr(x, y, z) < 7.5) {
					p.hurtServer(level, level.damageSources().magic(), (float) (8 * ModData.get(p).damageFactor()));
				}
			}
		});
	}

	/** Засчитывает удар и возвращает множитель ценности добычи. */
	static double hit(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		bind(server);
		Combo combo = COMBOS.getOrDefault(player.getUUID(), Combo.NONE).hit(server.getTickCount(), window(player));
		COMBOS.put(player.getUUID(), combo);
		return Combo.multiplier(combo.hits()) * (rushLeft > 0 ? 2 : 1);
	}

	private static int window(ServerPlayer player) {
		return Combo.WINDOW_TICKS * (ModData.get(player).has(Skill.COMBO_MASTER) ? 2 : 1);
	}

	static int combo(ServerPlayer player) {
		Combo combo = COMBOS.getOrDefault(player.getUUID(), Combo.NONE);
		return player.level().getServer().getTickCount() - combo.lastTick() <= window(player) ? combo.hits() : 0;
	}

	static int rushSeconds() {
		return (rushLeft + 19) / 20;
	}
}
