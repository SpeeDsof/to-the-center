package dev.digtothecenter.game;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Ability;
import dev.digtothecenter.core.BossFight;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Relic;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.data.TeamData;
import dev.digtothecenter.mob.MineMob;
import dev.digtothecenter.mob.MobKind;
import dev.digtothecenter.mob.ModMobs;
import dev.digtothecenter.net.Payloads;

/** Бой с Хранителем Ядра на дне шахты: три фазы, щит на пилонах, ярость в конце. */
public final class Boss {
	private static final String TAG = "dttc_boss";
	private static final int FLOOR_Y = Shaft.yOf(Shaft.FLOOR_ROW);
	private static final Vec3 CENTER = new Vec3(0.5, FLOOR_Y + 1, 0.5);
	private static final int[][] PYLONS = {{-6, -6}, {-6, 6}, {6, -6}, {6, 6}};
	private static final AABB ARENA = new AABB(-11, FLOOR_Y, -11, 12, FLOOR_Y + 11, 12);

	private static final Map<UUID, Integer> SWINGS = new HashMap<>();
	private static MinecraftServer owner;
	private static BossFight fight;
	private static MineMob warden;
	private static ServerBossEvent bar;
	private static int age;
	private static int empty;
	private static int nextAttack;

	private Boss() {
	}

	static boolean touches(AABB box) {
		return fight != null && warden != null && box.intersects(warden.getBoundingBox());
	}

	static void reset() {
		if (bar != null) {
			bar.removeAllPlayers();
		}
		if (warden != null) {
			warden.discard();
		}
		bar = null;
		fight = null;
		warden = null;
		empty = 0;
		SWINGS.clear();
	}

	static void tick(MinecraftServer server) {
		if (owner != server) {
			owner = server;
			warden = null;
			reset();
		}
		TeamData team = ModData.team(server);
		ServerLevel level = server.getLevel(DigToTheCenter.MINE);
		if (level == null || team.coreDead() || team.needsBuild() || team.nextRow() <= Shaft.FLOOR_ROW) {
			reset();
			return;
		}
		List<ServerPlayer> players = level.players().stream()
				.filter(p -> !p.isSpectator() && Shaft.depthOf(p.getY()) > Shaft.ARENA_TOP).toList();
		if (players.isEmpty()) {
			if (fight != null && ++empty > 600) {
				clearMinions(level);
				reset();
			} else if (bar != null) {
				bar.removeAllPlayers();
			}
			return;
		}
		empty = 0;
		if (fight == null) {
			start(level, players);
			if (fight == null) {
				return;
			}
		}
		if (warden.isRemoved()) {
			warden = spawnWarden(level);
			if (warden == null) {
				reset();
				return;
			}
		}
		for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
			if (!players.contains(player)) {
				bar.removePlayer(player);
			}
		}
		players.forEach(bar::addPlayer);
		bar.setProgress((float) fight.hp() / fight.maxHp());
		bar.setName(Component.translatable(fight.shield() ? "boss.digtothecenter.shield"
				: fight.enraged() ? "boss.digtothecenter.rage" : "boss.digtothecenter.open", fight.phase()));
		age++;
		if (age % 10 == 0 && fight.shield() && pylonsLeft(level) == 0) {
			fight.breakShield();
			say(players, "boss_open", 0xFF6BE675);
			sound(level, SoundEvents.GENERIC_EXPLODE.value(), 1.4F);
		}
		// Под щитом Хранитель стоит в центре и атакует издалека.
		warden.setNoAi(fight.shield());
		if (fight.shield()) {
			warden.setPos(CENTER.x, CENTER.y, CENTER.z);
		} else if (warden.getY() < FLOOR_Y || Math.abs(warden.getX()) > 10 || Math.abs(warden.getZ()) > 10) {
			warden.teleportTo(CENTER.x, CENTER.y, CENTER.z);
		}
		if (age % 4 == 0) {
			shieldParticles(level);
		}
		if (age >= nextAttack) {
			attack(level, players);
			nextAttack = age + (fight.enraged() ? 34 : 96 - 14 * fight.phase());
		}
	}

	private static MineMob spawnWarden(ServerLevel level) {
		MineMob mob = ModMobs.spawn(level, MobKind.WARDEN, CENTER.x, CENTER.y, CENTER.z, 5, 1, TAG);
		if (mob != null) {
			mob.setCustomName(Component.translatable("entity.digtothecenter.warden"));
		}
		return mob;
	}

	private static void start(ServerLevel level, List<ServerPlayer> players) {
		level.getEntitiesOfClass(MineMob.class, ARENA).forEach(MineMob::discard);
		warden = spawnWarden(level);
		if (warden == null) {
			return;
		}
		fight = new BossFight(players.size());
		age = 0;
		nextAttack = 70;
		bar = new ServerBossEvent(Component.translatable("boss.digtothecenter.shield", 1),
				BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_6);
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
		Vec3 heart = CENTER.add(0, 2.2, 0);
		for (int i = 0; i < 16; i++) {
			double angle = i * Math.PI / 8 + age * 0.08;
			Effects.puff(level, ParticleTypes.END_ROD, heart.add(Math.cos(angle) * 2.2, Math.sin(age * 0.1 + i) * 1.2, Math.sin(angle) * 2.2), 1, 0, 0);
		}
		for (int[] p : PYLONS) {
			BlockPos top = new BlockPos(p[0], FLOOR_Y + 3, p[1]);
			if (level.getBlockState(top).is(ModContent.PYLON)) {
				for (int i = 1; i < 8; i++) {
					Effects.puff(level, ParticleTypes.ELECTRIC_SPARK, Vec3.atCenterOf(top).lerp(heart, i / 8.0), 1, 0, 0);
				}
			}
		}
	}

	private static void attack(ServerLevel level, List<ServerPlayer> players) {
		RandomSource random = level.getRandom();
		ServerPlayer victim = players.get(random.nextInt(players.size()));
		// Первые три вида доступны всегда, рывок и призыв — без щита и со второй фазы.
		int kinds = fight.phase() >= 2 ? 5 : fight.shield() ? 3 : 4;
		switch (random.nextInt(kinds)) {
			case 0 -> shockwave(level);
			case 1 -> meteors(level, players);
			case 2 -> fissure(level, victim);
			case 3 -> {
				if (fight.shield()) {
					meteors(level, players);
				} else {
					charge(level, victim);
				}
			}
			default -> summon(level);
		}
		if (fight.phase() == 3 && random.nextBoolean()) {
			meteors(level, players);
		}
	}

	/** Кольцо огня расходится по полу: его надо перепрыгнуть. */
	private static void shockwave(ServerLevel level) {
		sound(level, SoundEvents.WARDEN_SONIC_CHARGE, 1.0F);
		BossFight current = fight;
		Vec3 from = warden.position();
		int rings = fight.phase() >= 3 ? 2 : 1;
		for (int r = 0; r < rings; r++) {
			int delay = 24 + r * 14;
			Effects.later(delay + 30, tick -> {
				if (fight != current) {
					return;
				}
				if (tick < delay) {
					if (tick % 3 == 0) {
						ring(level, from, 1.8, ParticleTypes.SOUL_FIRE_FLAME);
					}
					return;
				}
				double radius = (tick - delay) * 0.42;
				ring(level, from, radius, ParticleTypes.FLAME);
				for (ServerPlayer player : level.players()) {
					double distance = Math.hypot(player.getX() - from.x, player.getZ() - from.z);
					if (player.getY() < FLOOR_Y + 1.4 && Math.abs(distance - radius) < 0.35) {
						Combat.hurt(player, 9);
					}
				}
			}, () -> {
			});
		}
	}

	private static void ring(ServerLevel level, Vec3 center, double radius, ParticleOptions type) {
		int points = (int) (radius * 9) + 8;
		for (int i = 0; i < points; i++) {
			double angle = i * Math.PI * 2 / points;
			Effects.puff(level, type, new Vec3(center.x + Math.cos(angle) * radius, FLOOR_Y + 1.15, center.z + Math.sin(angle) * radius), 1, 0, 0);
		}
	}

	private static void meteors(ServerLevel level, List<ServerPlayer> players) {
		RandomSource random = level.getRandom();
		for (ServerPlayer player : players) {
			Combat.strike(level, new Vec3(player.getX(), FLOOR_Y + 1, player.getZ()), 2.2, 26, 11, ParticleTypes.LAVA, true);
		}
		for (int i = 0; i < 2 + fight.phase() * 3; i++) {
			Vec3 at = new Vec3(random.nextInt(17) - 8 + 0.5, FLOOR_Y + 1, random.nextInt(17) - 8 + 0.5);
			Combat.strike(level, at, 1.8, 26 + random.nextInt(16), 9, ParticleTypes.LAVA, true);
		}
	}

	/** Трещина: цепочка взрывов от Хранителя к игроку и дальше. */
	private static void fissure(ServerLevel level, ServerPlayer victim) {
		Vec3 from = warden.position();
		Vec3 direction = victim.position().subtract(from).multiply(1, 0, 1);
		direction = direction.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : direction.normalize();
		int lines = fight.phase() >= 2 ? 3 : 1;
		for (int line = 0; line < lines; line++) {
			Vec3 d = direction.yRot((float) ((line - (lines - 1) / 2.0) * 0.6));
			for (int i = 1; i <= 7; i++) {
				Vec3 at = from.add(d.scale(i * 1.7));
				Combat.strike(level, new Vec3(at.x, FLOOR_Y + 1, at.z), 1.1, 14 + i * 3, 10, ParticleTypes.SMOKE, false);
			}
		}
		sound(level, SoundEvents.ANVIL_LAND, 0.5F);
	}

	private static void charge(ServerLevel level, ServerPlayer victim) {
		MineMob boss = warden;
		BossFight current = fight;
		sound(level, SoundEvents.RAVAGER_ROAR, 0.7F);
		Vec3 target = victim.position();
		Effects.later(20, tick -> {
			if (tick % 4 == 0) {
				Vec3 from = boss.position();
				for (int i = 1; i < 10; i++) {
					Effects.puff(level, ParticleTypes.FLAME, from.lerp(target, i / 10.0).add(0, 0.2, 0), 1, 0.1, 0);
				}
			}
		}, () -> {
			if (fight != current || boss.isRemoved() || current.shield()) {
				return;
			}
			Vec3 step = target.subtract(boss.position()).multiply(1, 0, 1);
			boss.setDeltaMovement(step.scale(0.17).add(0, 0.35, 0));
			boss.hurtMarked = true;
			Combat.strike(level, new Vec3(target.x, FLOOR_Y + 1, target.z), 3.2, 12, 12, ParticleTypes.CRIT, false);
		});
	}

	private static void summon(ServerLevel level) {
		if (level.getEntitiesOfClass(MineMob.class, ARENA, m -> m.kind() != MobKind.WARDEN).size() >= 3) {
			shockwave(level);
			return;
		}
		RandomSource random = level.getRandom();
		for (int i = 0; i < fight.phase(); i++) {
			ModMobs.spawn(level, i % 2 == 0 ? MobKind.CRAWLER : MobKind.WRAITH, random.nextInt(13) - 6 + 0.5, FLOOR_Y + 1.2,
					random.nextInt(13) - 6 + 0.5, 5, 0.8, TAG);
		}
		sound(level, SoundEvents.EVOKER_PREPARE_SUMMON, 0.6F);
	}

	/** Удар инструментом по Хранителю. Не чаще двух раз в секунду с игрока. */
	static boolean melee(ServerPlayer player, MineMob target, float amount) {
		if (fight == null || target != warden) {
			return false;
		}
		int now = player.level().getServer().getTickCount();
		Integer last = SWINGS.get(player.getUUID());
		if (last != null && now >= last && now - last < 10) {
			return false;
		}
		SWINGS.put(player.getUUID(), now);
		// Слабый замах почти не ранит: вознаграждаются точные удары.
		return damage(player, BossFight.onBoss(ModData.get(player), amount));
	}

	/** Удар способностью. */
	static void hit(ServerPlayer player, Ability ability) {
		if (fight == null) {
			return;
		}
		PlayerData data = ModData.get(player);
		damage(player, Math.round(BossFight.abilityDamage(data, ability) * (data.has(Relic.SLAYER) ? 1.5 : 1)));
	}

	private static boolean damage(ServerPlayer player, long amount) {
		ServerLevel level = player.level();
		BossFight.Result result = fight.damage(amount);
		switch (result) {
			case BLOCKED -> player.displayClientMessage(Component.translatable("message.digtothecenter.shielded"), true);
			case HIT -> Effects.puff(level, ParticleTypes.CRIT, warden.position().add(0, 2.2, 0), 15, 0.9, 0.1);
			case SHIELD_UP -> {
				buildPylons(level);
				say(level.players(), "boss_shield", 0xFFFF5050);
				sound(level, SoundEvents.BEACON_ACTIVATE, 0.5F);
			}
			case DEAD -> die(level, player);
		}
		return result != BossFight.Result.BLOCKED;
	}

	/** Хранитель отдыхает, когда кого-то унесли в лагерь. */
	static void rescued() {
		if (fight != null) {
			fight.heal(fight.maxHp() / 10);
		}
	}

	private static void clearMinions(ServerLevel level) {
		level.getEntitiesOfClass(MineMob.class, ARENA).forEach(MineMob::discard);
	}

	private static void die(ServerLevel level, ServerPlayer finisher) {
		MinecraftServer server = level.getServer();
		Vec3 at = warden.position().add(0, 2, 0);
		clearMinions(level);
		Effects.puff(level, ParticleTypes.EXPLOSION_EMITTER, at, 8, 3.0, 0);
		Effects.puff(level, ParticleTypes.TOTEM_OF_UNDYING, at, 300, 4.0, 0.3);
		sound(level, SoundEvents.WARDEN_DEATH, 0.6F);
		sound(level, SoundEvents.GENERIC_EXPLODE.value(), 0.5F);
		level.setBlock(BlockPos.containing(CENTER), ModContent.CORE.defaultBlockState(), Block.UPDATE_ALL);
		reset();
		TeamData team = ModData.team(server).withCoreDead();
		ModData.setTeam(server, team);
		server.getPlayerList().broadcastSystemMessage(
				Component.translatable("message.digtothecenter.victory", finisher.getScoreboardName()), false);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			PlayerData data = ModData.get(player);
			ServerPlayNetworking.send(player, new Payloads.Victory(data.earned(), data.blocks(), team.playSeconds(),
					Long.bitCount(data.relics())));
		}
	}

	private static void say(List<ServerPlayer> players, String id, int color) {
		for (ServerPlayer player : players) {
			Notify.event(player, id, color);
		}
	}

	private static void sound(ServerLevel level, SoundEvent sound, float pitch) {
		level.playSound(null, BlockPos.containing(CENTER), sound, SoundSource.HOSTILE, 1.4F, pitch);
	}
}
