package dev.digtothecenter.game;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Artifact;
import dev.digtothecenter.core.BossFight;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.ToolTier;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.data.TeamData;
import dev.digtothecenter.net.Payloads;

/** Бой с Ядром Земли на дне шахты. */
public final class Boss {
	private static final int FLOOR_Y = Shaft.SURFACE_Y - Shaft.FLOOR_ROW;
	private static final BlockPos CORE = new BlockPos(0, Shaft.SURFACE_Y - Shaft.CORE_ROW, 0);
	private static final int[][] PYLONS = {{-6, -6}, {-6, 6}, {6, -6}, {6, 6}};
	private static final AABB ARENA = new AABB(-11, FLOOR_Y, -11, 12, FLOOR_Y + 11, 12);

	private static MinecraftServer owner;
	private static BossFight fight;
	private static ServerBossEvent bar;
	private static int age;
	private static int empty;

	private Boss() {
	}

	/** Достаёт ли способность, применённая в эту точку, до Ядра. */
	static boolean inReach(BlockPos target) {
		return fight != null && target.getY() < Shaft.SURFACE_Y - Shaft.CHAMBER_ROW + 1
				&& target.distSqr(CORE) <= 6 * 6;
	}

	static void reset() {
		if (bar != null) {
			bar.removeAllPlayers();
		}
		bar = null;
		fight = null;
		empty = 0;
	}

	static void tick(MinecraftServer server) {
		if (owner != server) {
			owner = server;
			reset();
		}
		TeamData team = ModData.team(server);
		ServerLevel level = server.getLevel(DigToTheCenter.MINE);
		if (level == null || team.completed() || team.needsBuild() || team.nextRow() <= Shaft.FLOOR_ROW) {
			reset();
			return;
		}
		List<ServerPlayer> players = level.players().stream()
				.filter(p -> !p.isSpectator() && Shaft.depthOf(p.getY()) > Shaft.CHAMBER_ROW).toList();
		if (players.isEmpty()) {
			if (fight != null && ++empty > 200) {
				level.getEntitiesOfClass(MagmaCube.class, ARENA).forEach(MagmaCube::discard);
				reset();
			}
			return;
		}
		empty = 0;
		if (fight == null) {
			start(level, players, team.era());
		}
		for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
			if (!players.contains(player)) {
				bar.removePlayer(player);
			}
		}
		players.forEach(bar::addPlayer);
		bar.setProgress((float) fight.hp() / fight.maxHp());
		bar.setName(Component.translatable(fight.shield() ? "boss.digtothecenter.shield" : "boss.digtothecenter.open",
				fight.phase()));
		age++;
		if (age % 10 == 0 && fight.shield() && pylonsLeft(level) == 0) {
			fight.breakShield();
			say(players, "boss_open", 0xFF6BE675);
			sound(level, SoundEvents.GENERIC_EXPLODE.value(), 1.4F);
		}
		if (age % 4 == 0) {
			shieldParticles(level);
		}
		int interval = 130 - 30 * fight.phase();
		if (age > 60 && age % interval == 0) {
			attack(level, players);
		}
	}

	private static void start(ServerLevel level, List<ServerPlayer> players, int era) {
		fight = new BossFight(players.size(), era);
		age = 0;
		bar = new ServerBossEvent(Component.translatable("boss.digtothecenter.shield", 1),
				BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_6);
		level.setBlock(CORE.below(), Blocks.CRYING_OBSIDIAN.defaultBlockState(), Block.UPDATE_ALL);
		level.setBlock(CORE, ModContent.CORE.defaultBlockState(), Block.UPDATE_ALL);
		buildPylons(level);
		say(players, "boss_start", 0xFFFF7A30);
		sound(level, SoundEvents.WITHER_SPAWN, 0.8F);
	}

	private static void buildPylons(ServerLevel level) {
		for (int[] p : PYLONS) {
			for (int h = 1; h <= 3; h++) {
				level.setBlock(new BlockPos(p[0], FLOOR_Y + h, p[1]), ModContent.PYLON.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
	}

	private static int pylonsLeft(ServerLevel level) {
		int left = 0;
		for (int[] p : PYLONS) {
			for (int h = 1; h <= 3; h++) {
				if (level.getBlockState(new BlockPos(p[0], FLOOR_Y + h, p[1])).is(ModContent.PYLON)) {
					left++;
				}
			}
		}
		return left;
	}

	private static void shieldParticles(ServerLevel level) {
		if (!fight.shield()) {
			return;
		}
		Vec3 core = Vec3.atCenterOf(CORE);
		for (int i = 0; i < 12; i++) {
			double angle = i * Math.PI / 6 + age * 0.08;
			puff(level, ParticleTypes.END_ROD, core.add(Math.cos(angle) * 1.6, Math.sin(age * 0.1 + i) * 0.6, Math.sin(angle) * 1.6), 1, 0);
		}
		// Лучи от уцелевших пилонов к Ядру.
		for (int[] p : PYLONS) {
			BlockPos top = new BlockPos(p[0], FLOOR_Y + 3, p[1]);
			if (level.getBlockState(top).is(ModContent.PYLON)) {
				for (int i = 1; i < 8; i++) {
					puff(level, ParticleTypes.ELECTRIC_SPARK, Vec3.atCenterOf(top).lerp(core, i / 8.0), 1, 0);
				}
			}
		}
	}

	private static void attack(ServerLevel level, List<ServerPlayer> players) {
		RandomSource random = level.getRandom();
		int kind = random.nextInt(fight.phase() > 1 ? 3 : 2);
		if (kind == 0) {
			shockwave(level);
		} else if (kind == 1) {
			for (ServerPlayer player : players) {
				meteor(level, player.position());
			}
			for (int i = 0; i < fight.phase() * 2; i++) {
				meteor(level, new Vec3(random.nextInt(15) - 7, FLOOR_Y + 1, random.nextInt(15) - 7));
			}
		} else if (level.getEntitiesOfClass(MagmaCube.class, ARENA).size() < 3) {
			for (int i = 0; i < 2; i++) {
				MagmaCube cube = EntityType.MAGMA_CUBE.create(level, EntitySpawnReason.COMMAND);
				if (cube != null) {
					cube.setSize(2, true);
					cube.setPos(random.nextInt(9) - 4 + 0.5, FLOOR_Y + 3, random.nextInt(9) - 4 + 0.5);
					level.addFreshEntity(cube);
				}
			}
			sound(level, SoundEvents.MAGMA_CUBE_SQUISH, 0.6F);
		}
	}

	/** Кольцо огня расходится по полу: его надо перепрыгнуть. */
	private static void shockwave(ServerLevel level) {
		sound(level, SoundEvents.WARDEN_SONIC_CHARGE, 1.0F);
		BossFight current = fight;
		Effects.later(54, tick -> {
			if (tick < 30 || fight != current) {
				if (tick < 30 && tick % 3 == 0) {
					ring(level, 1.5, ParticleTypes.SOUL_FIRE_FLAME);
				}
				return;
			}
			double radius = (tick - 30) * 0.42;
			ring(level, radius, ParticleTypes.FLAME);
			for (ServerPlayer player : level.players()) {
				double distance = Math.hypot(player.getX() - 0.5, player.getZ() - 0.5);
				if (player.getY() < FLOOR_Y + 1.4 && Math.abs(distance - radius) < 0.35) {
					player.hurtServer(level, level.damageSources().magic(), (float) (5 * ModData.get(player).damageFactor()));
				}
			}
		}, () -> {
		});
	}

	private static void ring(ServerLevel level, double radius, ParticleOptions type) {
		int points = (int) (radius * 9) + 8;
		for (int i = 0; i < points; i++) {
			double angle = i * Math.PI * 2 / points;
			puff(level, type, new Vec3(0.5 + Math.cos(angle) * radius, FLOOR_Y + 1.15, 0.5 + Math.sin(angle) * radius), 1, 0);
		}
	}

	private static void meteor(ServerLevel level, Vec3 at) {
		Vec3 ground = new Vec3(at.x, FLOOR_Y + 1.1, at.z);
		BossFight current = fight;
		Effects.later(32, tick -> {
			for (int i = 0; i < 8; i++) {
				double angle = i * Math.PI / 4;
				puff(level, ParticleTypes.FLAME, ground.add(Math.cos(angle) * 1.6, 0, Math.sin(angle) * 1.6), 1, 0);
			}
			puff(level, ParticleTypes.LAVA, ground.add(0, 7 - tick * 0.22, 0), 2, 0.1);
		}, () -> {
			if (fight != current) {
				return;
			}
			puff(level, ParticleTypes.EXPLOSION, ground, 3, 0.5);
			level.playSound(null, BlockPos.containing(ground), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.6F, 1.3F);
			for (ServerPlayer player : level.players()) {
				if (player.position().distanceToSqr(ground) < 3.2) {
					player.hurtServer(level, level.damageSources().magic(), (float) (6 * ModData.get(player).damageFactor()));
				}
			}
		});
	}

	/** Удар копалкой по блоку Ядра или взрыв способности рядом с ним. */
	static void hit(ServerPlayer player, ToolTier tier, boolean ability) {
		if (fight == null) {
			return;
		}
		ServerLevel level = player.level();
		PlayerData data = ModData.get(player);
		BossFight.Result result = fight.damage(BossFight.damageOf(tier, data, ability));
		switch (result) {
			case BLOCKED -> player.displayClientMessage(Component.translatable("message.digtothecenter.shielded"), true);
			case HIT -> {
				puff(level, ParticleTypes.CRIT, Vec3.atCenterOf(CORE), 15, 0.6);
				level.playSound(null, CORE, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 1.5F, 0.7F);
			}
			case SHIELD_UP -> {
				buildPylons(level);
				say(level.players(), "boss_shield", 0xFFFF5050);
				sound(level, SoundEvents.BEACON_ACTIVATE, 0.5F);
			}
			case DEAD -> die(level, player);
		}
	}

	private static void die(ServerLevel level, ServerPlayer finisher) {
		MinecraftServer server = level.getServer();
		TeamData team = ModData.team(server);
		level.setBlock(CORE, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.getEntitiesOfClass(MagmaCube.class, ARENA).forEach(MagmaCube::discard);
		puff(level, ParticleTypes.EXPLOSION_EMITTER, Vec3.atCenterOf(CORE), 8, 3.0);
		puff(level, ParticleTypes.TOTEM_OF_UNDYING, Vec3.atCenterOf(CORE), 300, 4.0);
		sound(level, SoundEvents.GENERIC_EXPLODE.value(), 0.5F);
		reset();
		ModData.setTeam(server, team.withCompleted().withDeepest(Shaft.CHAMBER_ROW));
		server.getPlayerList().broadcastSystemMessage(
				Component.translatable("message.digtothecenter.victory", finisher.getScoreboardName()), false);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (Travel.inMine(player)) {
				Progression.grantArtifact(player, Artifact.EARTH_HEART);
			}
			PlayerData data = ModData.get(player);
			ServerPlayNetworking.send(player, new Payloads.Victory(data.earned(), data.blocksMined(), data.level()));
		}
	}

	private static void say(List<ServerPlayer> players, String id, int color) {
		for (ServerPlayer player : players) {
			Progression.toast(player, Component.translatable("event.digtothecenter." + id),
					Component.translatable("event.digtothecenter." + id + ".desc"), color);
		}
	}

	private static void puff(ServerLevel level, ParticleOptions type, Vec3 at, int count, double spread) {
		level.sendParticles(type, at.x, at.y, at.z, count, spread, spread, spread, 0.02);
	}

	private static void sound(ServerLevel level, SoundEvent sound, float pitch) {
		level.playSound(null, CORE, sound, SoundSource.HOSTILE, 1.2F, pitch);
	}
}
