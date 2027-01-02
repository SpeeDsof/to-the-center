package dev.digtothecenter.game;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import dev.digtothecenter.content.MineBlock;
import dev.digtothecenter.core.Ability;
import dev.digtothecenter.core.BossFight;
import dev.digtothecenter.core.Gear;
import dev.digtothecenter.core.Ore;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Relic;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.Tool;
import dev.digtothecenter.core.Zone;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.data.TeamData;
import dev.digtothecenter.mob.MineMob;
import dev.digtothecenter.mob.MobKind;
import dev.digtothecenter.mob.ModMobs;

/** Копание: обычные удары, способности и всё, что прячется в породе. */
public final class MineActions {
	private static final Map<UUID, Integer> MIDAS = new HashMap<>();
	private static final Map<UUID, long[]> COOLDOWNS = new HashMap<>();

	private MineActions() {
	}

	// ---- обычный удар ----

	/** Вызывается после того как игрок сам сломал блок. */
	static void onBreak(ServerPlayer player, BlockPos pos, BlockState state) {
		if (!Travel.inMine(player) || player.isCreative() || !(state.getBlock() instanceof MineBlock block)) {
			return;
		}
		PlayerData data = ModData.get(player);
		Haul haul = new Haul();
		take(player, block, pos, haul);
		Set<Shaft.Pos> extra = new HashSet<>(pattern(player, Tool.byIndex(data.tool()), pos));
		if (data.gear(Gear.POWER) >= Gear.POWER.milestone() && player.getRandom().nextFloat() < 0.12F) {
			extra.addAll(sphere(pos, 1));
			Effects.puff(player.level(), ParticleTypes.CRIT, Vec3.atCenterOf(pos), 20, 0.8, 0.2);
		}
		if (data.has(Relic.BOMBER) && player.getRandom().nextFloat() < 0.08F) {
			extra.addAll(sphere(pos, 2));
			Effects.puff(player.level(), ParticleTypes.EXPLOSION, Vec3.atCenterOf(pos), 3, 0.8, 0);
			Effects.sound(player.level(), pos, SoundEvents.GENERIC_EXPLODE.value(), 0.4F, 1.6F);
		}
		if (data.has(Relic.VEIN_MINER) && block.ore() != null) {
			extra.addAll(vein(player.level(), pos, block));
		}
		breakAll(player, new ArrayList<>(extra), haul);
		reward(player, haul);
		ambush(player, pos, block);
	}

	/** Иногда из породы что-то выползает. */
	private static void ambush(ServerPlayer player, BlockPos pos, MineBlock block) {
		ServerLevel level = player.level();
		int row = Shaft.rowOf(pos.getY());
		if (block.kind() != MineBlock.Kind.ROCK || row < 6 || level.getDifficulty() == Difficulty.PEACEFUL
				|| player.getRandom().nextInt(110) != 0) {
			return;
		}
		if (level.getEntitiesOfClass(MineMob.class, new AABB(pos).inflate(16)).size() >= 3) {
			return;
		}
		int zone = Shaft.zoneOf(row);
		MobKind kind = zone >= 2 && player.getRandom().nextInt(3) == 0 ? MobKind.WRAITH
				: zone >= 1 && player.getRandom().nextInt(3) == 0 ? MobKind.MINER : MobKind.CRAWLER;
		ModMobs.spawn(level, kind, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, zone, 1, "dttc_wild");
		Effects.puff(level, ParticleTypes.SOUL_FIRE_FLAME, Vec3.atCenterOf(pos), 20, 0.5, 0.03);
		player.displayClientMessage(Component.translatable("message.digtothecenter.ambush"), true);
	}

	/** Забой по размеру инструмента: поперёк взгляда и в глубину. */
	private static List<Shaft.Pos> pattern(ServerPlayer player, Tool tool, BlockPos pos) {
		List<Shaft.Pos> result = new ArrayList<>();
		if (tool.width <= 1) {
			return result;
		}
		boolean vertical = Math.abs(player.getXRot()) > 45;
		Direction forward = vertical ? (player.getXRot() > 0 ? Direction.DOWN : Direction.UP) : player.getDirection();
		Direction right = player.getDirection().getClockWise();
		Direction up = vertical ? player.getDirection() : Direction.UP;
		for (int d = 0; d < tool.depth; d++) {
			for (int a = -1; a <= 1; a++) {
				for (int b = -1; b <= 1; b++) {
					BlockPos q = pos.relative(forward, d).relative(right, a).relative(up, b);
					if (Shaft.isInside(q.getX(), q.getY(), q.getZ())) {
						result.add(new Shaft.Pos(q.getX(), q.getY(), q.getZ()));
					}
				}
			}
		}
		return result;
	}

	/** Соседние блоки той же руды, не больше 24. */
	private static List<Shaft.Pos> vein(ServerLevel level, BlockPos start, MineBlock ore) {
		List<Shaft.Pos> result = new ArrayList<>();
		Set<BlockPos> seen = new HashSet<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		queue.add(start);
		while (!queue.isEmpty() && result.size() < 24) {
			BlockPos p = queue.removeFirst();
			for (Direction d : Direction.values()) {
				BlockPos q = p.relative(d);
				if (seen.add(q) && level.getBlockState(q).is(ore)) {
					result.add(new Shaft.Pos(q.getX(), q.getY(), q.getZ()));
					queue.add(q);
				}
			}
		}
		return result;
	}

	private static List<Shaft.Pos> sphere(BlockPos center, int r) {
		List<Shaft.Pos> result = new ArrayList<>();
		for (int x = -r; x <= r; x++) {
			for (int y = -r; y <= r; y++) {
				for (int z = -r; z <= r; z++) {
					if (x * x + y * y + z * z <= r * r
							&& Shaft.isInside(center.getX() + x, center.getY() + y, center.getZ() + z)) {
						result.add(new Shaft.Pos(center.getX() + x, center.getY() + y, center.getZ() + z));
					}
				}
			}
		}
		return result;
	}

	/** Ломает всё, что можно; руду при полном рюкзаке оставляет на месте. */
	private static void breakAll(ServerPlayer player, List<Shaft.Pos> area, Haul haul) {
		ServerLevel level = player.level();
		for (Shaft.Pos p : area) {
			BlockPos pos = new BlockPos(p.x(), p.y(), p.z());
			if (!(level.getBlockState(pos).getBlock() instanceof MineBlock block) || block.kind() == MineBlock.Kind.CORE) {
				continue;
			}
			if (block.kind() == MineBlock.Kind.ORE && !room(player, haul)) {
				continue;
			}
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			take(player, block, pos, haul);
		}
	}

	private static boolean room(ServerPlayer player, Haul haul) {
		PlayerData data = ModData.get(player);
		return data.has(Relic.COURIER) || data.bagSize() + haul.oreCount < data.capacity();
	}

	// ---- что лежало в блоке ----

	private static void take(ServerPlayer player, MineBlock block, BlockPos pos, Haul haul) {
		haul.blocks++;
		PlayerData data = ModData.get(player);
		ServerLevel level = player.level();
		Zone zone = Zone.byIndex(Shaft.zoneOf(Shaft.rowOf(pos.getY())));
		Vec3 at = Vec3.atCenterOf(pos);
		switch (block.kind()) {
			case ROCK -> {
				long value = zone.rockValue;
				if (data.has(Relic.MIDAS) && MIDAS.merge(player.getUUID(), 1, Integer::sum) >= 40) {
					MIDAS.put(player.getUUID(), 0);
					value *= 50;
					Effects.puff(level, ParticleTypes.TOTEM_OF_UNDYING, at, 25, 0.3, 0.3);
				}
				haul.coins += value;
			}
			case ORE -> {
				int count = player.getRandom().nextDouble() < data.luck() ? 2 : 1;
				haul.ores[block.ore().ordinal()] += count;
				haul.oreCount += count;
			}
			case SHARD -> shard(player, at);
			case RELIC -> {
				ModData.set(player, data.addPick(new java.util.Random()));
				Notify.event(player, "reliquary", 0xFFC78BFF);
				Effects.puff(level, ParticleTypes.TOTEM_OF_UNDYING, at, 40, 0.3, 0.4);
			}
			case CHEST -> {
				boolean rich = data.gear(Gear.FORTUNE) >= Gear.FORTUNE.milestone();
				long coins = zone.rockValue * (data.has(Relic.TREASURE) ? 160L : 80L) * (rich ? 2 : 1);
				haul.coins += coins;
				int count = data.has(Relic.TREASURE) ? 16 : 8;
				haul.ores[zone.common().ordinal()] += count;
				haul.oreCount += count;
				Notify.toast(player, Component.translatable("block.digtothecenter.supply_chest"),
						Component.translatable("toast.digtothecenter.chest", coins, count,
								Component.translatable("ore.digtothecenter." + zone.common().id)), 0xFFFFD447);
				Effects.puff(level, ParticleTypes.HAPPY_VILLAGER, at, 20, 0.6, 0);
				Effects.sound(level, pos, SoundEvents.CHEST_OPEN, 1.0F, 1.0F);
			}
			case TNT -> {
				Effects.sound(level, pos, SoundEvents.TNT_PRIMED, 1.0F, 1.0F);
				Effects.later(30, age -> Effects.puff(level, ParticleTypes.SMOKE, at, 2, 0.1, 0.01), () -> blast(player, pos, 3, 6));
			}
			case HAZARD -> hazard(player, block.zone().hazard, pos);
			case CORE, PYLON, VAULT -> {
			}
		}
	}

	private static void shard(ServerPlayer player, Vec3 at) {
		var server = player.level().getServer();
		TeamData team = ModData.team(server);
		ModData.setTeam(server, team.withShards(team.shards() + 1));
		Effects.puff(player.level(), ParticleTypes.END_ROD, at, 40, 0.4, 0.15);
		for (ServerPlayer other : server.getPlayerList().getPlayers()) {
			Notify.toast(other, Component.translatable("toast.digtothecenter.shard", team.shards() + 1, 3),
					Component.translatable(team.shards() + 1 >= 3 ? "toast.digtothecenter.go_altar" : "toast.digtothecenter.more_shards"),
					0xFF5AE1EB);
			other.level().playSound(null, other.blockPosition(), SoundEvents.PLAYER_LEVELUP,
					net.minecraft.sounds.SoundSource.PLAYERS, 0.7F, 1.8F);
		}
	}

	/** Взрыв со сбором добычи и уроном тем, кто рядом. */
	private static void blast(ServerPlayer player, BlockPos pos, int radius, float damage) {
		if (player.isRemoved() || !Travel.inMine(player)) {
			return;
		}
		ServerLevel level = player.level();
		Effects.puff(level, ParticleTypes.EXPLOSION_EMITTER, Vec3.atCenterOf(pos), 1, 0, 0);
		Effects.sound(level, pos, SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 1.0F);
		if (player.position().distanceToSqr(Vec3.atCenterOf(pos)) < (radius + 1.0) * (radius + 1.0)) {
			hurt(player, damage);
		}
		Haul haul = new Haul();
		breakAll(player, sphere(pos, radius), haul);
		reward(player, haul);
	}

	static void hurt(ServerPlayer player, float damage) {
		ServerLevel level = player.level();
		player.hurtServer(level, level.damageSources().magic(), (float) (damage * ModData.get(player).damageFactor()));
	}

	private static void hazard(ServerPlayer player, Zone.Hazard hazard, BlockPos pos) {
		ServerLevel level = player.level();
		Vec3 at = Vec3.atCenterOf(pos);
		switch (hazard) {
			case LOOSE_ROCK -> {
				player.displayClientMessage(Component.translatable("message.digtothecenter.loose_rock"), true);
				Effects.later(25, age -> Effects.puff(level, ParticleTypes.ASH, at.add(0, 2, 0), 20, 1.0, 0.02), () -> {
					Effects.puff(level, ParticleTypes.EXPLOSION, at, 6, 1.2, 0);
					Effects.sound(level, pos, SoundEvents.ANVIL_LAND, 0.8F, 0.6F);
					if (!player.isRemoved() && player.position().distanceToSqr(at) < 9) {
						hurt(player, 5);
					}
				});
			}
			case UNSTABLE_CRYSTAL -> {
				player.displayClientMessage(Component.translatable("message.digtothecenter.unstable"), true);
				Effects.later(20, age -> Effects.puff(level, ParticleTypes.END_ROD, at, 3, 0.3, 0.05),
						() -> blast(player, pos, 2, 5));
			}
			case GAS -> {
				player.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
				player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1));
				Effects.puff(level, ParticleTypes.SNEEZE, at, 60, 1.2, 0.02);
				player.displayClientMessage(Component.translatable("message.digtothecenter.gas"), true);
			}
			case VOID_POCKET -> {
				player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 1));
				player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
				Effects.puff(level, ParticleTypes.REVERSE_PORTAL, at, 60, 0.8, 0.2);
				player.displayClientMessage(Component.translatable("message.digtothecenter.void"), true);
			}
			case LAVA_POCKET -> {
				Effects.puff(level, ParticleTypes.LAVA, at, 30, 0.5, 0);
				Effects.sound(level, pos, SoundEvents.LAVA_POP, 2.0F, 0.8F);
				if (player.position().distanceToSqr(at) < 25 && !ModData.get(player).has(Relic.SALAMANDER)) {
					player.igniteForSeconds(2);
					hurt(player, 4);
				}
				player.displayClientMessage(Component.translatable("message.digtothecenter.lava"), true);
			}
			case NONE -> {
			}
		}
	}

	// ---- способности ----

	/** Остаток перезарядки в процентах. */
	static int cooldownPercent(ServerPlayer player, Ability ability) {
		long[] ready = COOLDOWNS.get(player.getUUID());
		if (ready == null) {
			return 0;
		}
		long left = ready[ability.ordinal()] - player.level().getServer().getTickCount();
		double full = ability.cooldownSeconds * 20 * ModData.get(player).cooldownFactor();
		// Значение из прошлого мира в той же игре не должно держать перезарядку вечно.
		return left <= 0 || left > full + 20 ? 0 : (int) Math.clamp(Math.ceil(left * 100 / full), 1, 100);
	}

	static void cast(ServerPlayer player, Ability ability) {
		PlayerData data = ModData.get(player);
		int level = data.ability(ability);
		if (level <= 0 || !Travel.inMine(player) || player.isSpectator() || cooldownPercent(player, ability) > 0
				|| player.getY() >= Shaft.SURFACE_Y + 1 && player.getXRot() < 30) {
			return;
		}
		int boom = (data.has(Relic.BIG_BOOM) ? 1 : 0) + (data.gear(Gear.CATALYST) >= Gear.CATALYST.milestone() ? 1 : 0);
		ServerLevel world = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		HitResult hit = player.pick(32, 0.0F, false);
		BlockPos target = hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK ? b.getBlockPos()
				: BlockPos.containing(eye.add(look.scale(10)));
		long[] ready = COOLDOWNS.computeIfAbsent(player.getUUID(), k -> new long[Ability.values().length]);
		ready[ability.ordinal()] = world.getServer().getTickCount()
				+ Math.round(ability.cooldownSeconds * 20 * data.cooldownFactor());
		switch (ability) {
			case DYNAMITE -> dynamite(player, eye.add(look), target, 1 + level + boom);
			case LASER -> laser(player, eye, look, 10 + 6 * level, boom);
			case BLACK_HOLE -> blackHole(player, target, 2 + level + boom);
			case LIGHTNING -> lightning(player, target, level, boom);
		}
	}

	private static boolean gone(ServerPlayer player, ServerLevel level) {
		return player.isRemoved() || player.level() != level;
	}

	private static void dynamite(ServerPlayer player, Vec3 from, BlockPos target, int radius) {
		ServerLevel level = player.level();
		Vec3 to = Vec3.atCenterOf(target).add(0, 0.6, 0);
		Effects.later(30, age -> {
			Vec3 at = age < 8 ? from.lerp(to, age / 8.0).add(0, Math.sin(age / 8.0 * Math.PI), 0) : to;
			Effects.puff(level, ParticleTypes.FLAME, at, 2, 0.05, 0.01);
			Effects.puff(level, ParticleTypes.SMOKE, at, 3, 0.1, 0.01);
			if (age % 6 == 0) {
				Effects.sound(level, target, SoundEvents.NOTE_BLOCK_HAT.value(), 1.0F, 1.0F + age / 30.0F);
			}
		}, () -> {
			if (gone(player, level)) {
				return;
			}
			List<Shaft.Pos> area = sphere(target, radius);
			Effects.debris(level, area);
			Effects.puff(level, ParticleTypes.EXPLOSION_EMITTER, to, 1, 0, 0);
			Effects.sound(level, target, SoundEvents.GENERIC_EXPLODE.value(), 1.2F, 0.9F);
			finishAbility(player, Ability.DYNAMITE, area, target, radius);
		});
	}

	private static void laser(ServerPlayer player, Vec3 eye, Vec3 look, int length, int extra) {
		ServerLevel level = player.level();
		Set<Shaft.Pos> area = new HashSet<>();
		for (double t = 1.5; t <= length; t += 0.5) {
			Vec3 at = eye.add(look.scale(t));
			BlockPos center = BlockPos.containing(at);
			for (int x = -1 - extra; x <= 1 + extra; x++) {
				for (int y = -1; y <= 1; y++) {
					for (int z = -1 - extra; z <= 1 + extra; z++) {
						if (Shaft.isInside(center.getX() + x, center.getY() + y, center.getZ() + z)) {
							area.add(new Shaft.Pos(center.getX() + x, center.getY() + y, center.getZ() + z));
						}
					}
				}
			}
			Effects.puff(level, ParticleTypes.END_ROD, at, 3, 0.15, 0.01);
			Effects.puff(level, ParticleTypes.ELECTRIC_SPARK, at, 8, 0.8, 0.2);
		}
		BlockPos end = BlockPos.containing(eye.add(look.scale(length)));
		Effects.sound(level, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, 1.2F, 2.0F);
		List<Shaft.Pos> list = new ArrayList<>(area);
		Effects.debris(level, list);
		finishAbility(player, Ability.LASER, list, end, length);
	}

	private static void blackHole(ServerPlayer player, BlockPos target, int radius) {
		ServerLevel level = player.level();
		Vec3 center = Vec3.atCenterOf(target).add(0, 0.5, 0);
		Effects.sound(level, target, SoundEvents.PORTAL_TRIGGER, 0.6F, 1.8F);
		Effects.later(32, age -> {
			for (int arm = 0; arm < 3; arm++) {
				for (int i = 0; i < 10; i++) {
					double r = 0.4 + i * radius / 9.0;
					double angle = age * 0.45 + i * 0.5 + arm * Math.PI * 2 / 3;
					Effects.puff(level, ParticleTypes.REVERSE_PORTAL, center.add(Math.cos(angle) * r, 0, Math.sin(angle) * r), 2, 0.05, 0.01);
				}
			}
			Effects.puff(level, ParticleTypes.SQUID_INK, center, 2, 0.15, 0.01);
		}, () -> {
			if (gone(player, level)) {
				return;
			}
			List<Shaft.Pos> area = sphere(target, radius);
			Effects.debris(level, area);
			Effects.puff(level, ParticleTypes.EXPLOSION, center, 8, radius / 3.0, 0);
			Effects.sound(level, target, SoundEvents.GENERIC_EXPLODE.value(), 0.9F, 1.6F);
			finishAbility(player, Ability.BLACK_HOLE, area, target, radius);
		});
	}

	/** Молния прыгает по врагам рядом и раскалывает породу там, куда смотрят. */
	private static void lightning(ServerPlayer player, BlockPos target, int power, int extra) {
		ServerLevel level = player.level();
		float damage = BossFight.abilityDamage(ModData.get(player), Ability.LIGHTNING);
		List<Mob> mobs = new ArrayList<>(level.getEntitiesOfClass(Mob.class, new AABB(player.blockPosition()).inflate(14), Mob::isAlive));
		Vec3 from = player.getEyePosition().add(0, -0.3, 0);
		for (int i = 0; i < 3 + 3 * power && !mobs.isEmpty(); i++) {
			Vec3 origin = from;
			mobs.sort(Comparator.comparingDouble(m -> m.position().distanceToSqr(origin)));
			Mob mob = mobs.removeFirst();
			Vec3 to = mob.position().add(0, mob.getBbHeight() / 2, 0);
			arc(level, from, to);
			if (mob instanceof MineMob mine && mine.kind() == MobKind.WARDEN) {
				Boss.hit(player, Ability.LIGHTNING);
			} else {
				mob.hurtServer(level, level.damageSources().playerAttack(player), damage);
				from = to;
			}
		}
		arc(level, player.getEyePosition().add(0, -0.3, 0), Vec3.atCenterOf(target));
		Effects.sound(level, target, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6F, 1.6F);
		List<Shaft.Pos> area = sphere(target, power + extra);
		Effects.debris(level, area);
		Haul haul = new Haul();
		breakAll(player, area, haul);
		reward(player, haul);
	}

	private static void arc(ServerLevel level, Vec3 from, Vec3 to) {
		int steps = (int) (from.distanceTo(to) * 4) + 1;
		for (int i = 0; i <= steps; i++) {
			Effects.puff(level, ParticleTypes.ELECTRIC_SPARK, from.lerp(to, (double) i / steps), 2, 0.08, 0.02);
		}
	}

	private static void finishAbility(ServerPlayer player, Ability ability, List<Shaft.Pos> area, BlockPos center, int reach) {
		ServerLevel level = player.level();
		Haul haul = new Haul();
		breakAll(player, area, haul);
		reward(player, haul);
		// Враги в зоне поражения и Хранитель.
		float damage = BossFight.abilityDamage(ModData.get(player), ability);
		AABB box = ability == Ability.LASER ? new AABB(player.position(), Vec3.atCenterOf(center)).inflate(1.5)
				: new AABB(center).inflate(reach + 1);
		for (Mob mob : level.getEntitiesOfClass(Mob.class, box)) {
			if (!(mob instanceof MineMob mine && mine.kind() == MobKind.WARDEN)) {
				mob.hurtServer(level, level.damageSources().playerAttack(player), damage);
			}
		}
		if (Boss.touches(box)) {
			Boss.hit(player, ability);
		}
	}

	// ---- награда ----

	private static final class Haul {
		long blocks;
		long coins;
		int oreCount;
		final int[] ores = new int[Ore.values().length];
	}

	private static void reward(ServerPlayer player, Haul haul) {
		if (haul.blocks == 0) {
			return;
		}
		PlayerData data = ModData.get(player).mined(haul.blocks);
		for (Ore ore : Ore.values()) {
			int count = haul.ores[ore.ordinal()];
			if (count > 0) {
				if (data.has(Relic.COURIER) && data.bagSize() + count > data.capacity()) {
					data = data.deposit();
				}
				data = data.collect(ore, count);
			}
		}
		if (haul.coins > 0) {
			long coins = Math.round(haul.coins * Rush.hit(player) * data.sellFactor());
			data = data.addEarned(coins);
			ModData.set(player, data);
			ModData.setBalance(player, ModData.balance(player) + coins);
		} else {
			ModData.set(player, data);
		}
		if (haul.oreCount > 0 && data.bagSize() >= data.capacity()) {
			player.displayClientMessage(Component.translatable("message.digtothecenter.bag_full"), true);
		}
	}
}
