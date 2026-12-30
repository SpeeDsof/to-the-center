package dev.digtothecenter.game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import dev.digtothecenter.content.FindBlock;
import dev.digtothecenter.content.MineBlock;
import dev.digtothecenter.content.MineToolItem;
import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Contract;
import dev.digtothecenter.core.Economy;
import dev.digtothecenter.core.Layer;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.Skill;
import dev.digtothecenter.core.ToolTier;
import dev.digtothecenter.data.ModData;

public final class MineActions {
	private static final int AFTERSHOCK_EVERY = 60;
	private static final Map<UUID, Integer> SHOCK = new HashMap<>();

	private MineActions() {
	}

	/** Обычное ломание блока киркой/буром: награда и соседние блоки по шаблону инструмента. */
	static void onBreak(ServerPlayer player, BlockPos pos, BlockState state) {
		if (!Travel.inMine(player) || player.isCreative() || !(state.getBlock() instanceof MineBlock block)) {
			return;
		}
		PlayerData data = ModData.get(player);
		Haul haul = new Haul();
		if (block instanceof FindBlock find) {
			found(player, find, pos, haul);
		} else if (block.layer() != null) {
			haul.add(player, block);
		}
		int tier = Math.max(0, MineBlock.heldTier(player));
		if (player.getMainHandItem().getItem() instanceof MineToolItem tool && tool.tier() != ToolTier.SCOOP
				&& tool.tier().ordinal() <= data.tool()) {
			breakAll(player, pattern(player, pos), haul, tier);
		}
		Shaft.Pos at = new Shaft.Pos(pos.getX(), pos.getY(), pos.getZ());
		if (data.has(Skill.SPARK) && player.getRandom().nextFloat() < 0.07F) {
			breakAll(player, Shaft.sphere(at, 2), haul, tier);
			burst(player.level(), pos, 1);
		}
		if (data.has(Skill.AFTERSHOCK) && SHOCK.merge(player.getUUID(), 1, Integer::sum) >= AFTERSHOCK_EVERY) {
			SHOCK.put(player.getUUID(), 0);
			breakAll(player, Shaft.sphere(at, 3), haul, tier);
			burst(player.level(), pos, 4);
		}
		reward(player, haul, false);
	}

	private static void burst(ServerLevel level, BlockPos pos, int count) {
		level.sendParticles(ParticleTypes.EXPLOSION, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, count, 1.0, 1.0, 1.0, 0);
		level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.4F, 1.6F);
	}

	/** Способность по правой кнопке. Возвращает перезарядку в тиках; 0 — применить не получилось. */
	public static int useAbility(ServerPlayer player, ToolTier tier) {
		if (!Travel.inMine(player) || player.isCreative() || player.isSpectator()
				|| tier.ordinal() > ModData.get(player).tool()) {
			return 0;
		}
		HitResult hit = player.pick(32, 0.0F, false);
		if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
			return 0;
		}
		PlayerData data = ModData.get(player);
		int cooldown = Math.max(20, (int) Math.round(tier.cooldownTicks() * data.cooldownFactor()));
		BlockPos p = blockHit.getBlockPos();
		Shaft.Pos target = new Shaft.Pos(p.getX(), p.getY(), p.getZ());
		int extra = data.has(Skill.BLAST) ? 1 : 0;
		List<Shaft.Pos> area = switch (tier) {
			case STICKY_BOMB -> Shaft.sphere(target, 2 + extra);
			case PLASMA_CUTTER -> Shaft.column(target, 1, 8 + 3 * extra);
			case BLACK_HOLE -> Shaft.sphere(target, 4 + extra);
			case ORBITAL_DRILL -> Shaft.slab(target.y(), 4 + extra);
			default -> List.of();
		};
		ServerLevel level = player.level();
		boolean boss = Boss.inReach(p);
		if (!boss && area.stream().noneMatch(q -> {
			BlockPos pos = new BlockPos(q.x(), q.y(), q.z());
			return level.getBlockState(pos).getBlock() instanceof MineBlock block && block.requiredTier(pos) <= tier.ordinal();
		})) {
			return 0;
		}
		boolean direct = tier == ToolTier.BLACK_HOLE || tier == ToolTier.ORBITAL_DRILL;
		if (!direct && !boss && data.bagCount() >= data.capacity()) {
			player.displayClientMessage(Component.translatable("message.digtothecenter.bag_full"), true);
			return 0;
		}
		Haul haul = new Haul();
		Effects.ability(player, tier, p, area, part -> breakAll(player, part, haul, tier.ordinal()), () -> {
			if (boss) {
				Boss.hit(player, tier, true);
			}
			if (haul.count > 0 || haul.finds > 0) {
				reward(player, haul, direct);
			}
		});
		return cooldown;
	}

	/** 3x3 поперёк взгляда. */
	private static List<Shaft.Pos> pattern(ServerPlayer player, BlockPos pos) {
		if (Math.abs(player.getXRot()) > 45) {
			return Shaft.column(new Shaft.Pos(pos.getX(), pos.getY(), pos.getZ()), 1, 1);
		}
		Direction side = player.getDirection().getClockWise();
		List<Shaft.Pos> result = new ArrayList<>();
		for (int a = -1; a <= 1; a++) {
			for (int b = -1; b <= 1; b++) {
				BlockPos q = pos.relative(side, a).above(b);
				if (Shaft.isDestructible(q.getX(), q.getY(), q.getZ())) {
					result.add(new Shaft.Pos(q.getX(), q.getY(), q.getZ()));
				}
			}
		}
		return result;
	}

	private static void breakAll(ServerPlayer player, List<Shaft.Pos> area, Haul haul, int tier) {
		ServerLevel level = player.level();
		for (Shaft.Pos p : area) {
			BlockPos pos = new BlockPos(p.x(), p.y(), p.z());
			if (level.getBlockState(pos).getBlock() instanceof MineBlock block && block != ModContent.CORE
					&& block.requiredTier(pos) <= tier) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				if (block instanceof FindBlock find) {
					found(player, find, pos, haul);
				} else if (block.layer() != null) {
					haul.add(player, block);
				}
			}
		}
	}

	/** Что происходит, когда вскрыли особый блок. */
	private static void found(ServerPlayer player, FindBlock block, BlockPos pos, Haul haul) {
		PlayerData data = ModData.get(player);
		ServerLevel level = player.level();
		Layer layer = Layer.atRow(Shaft.rowOf(pos.getY()));
		double x = pos.getX() + 0.5;
		double y = pos.getY() + 0.5;
		double z = pos.getZ() + 0.5;
		double loot = data.has(Skill.SENSE) ? 1.5 : 1;
		switch (block.find()) {
			case CHEST -> {
				haul.finds++;
				long money = Math.round(layer.value() * 120 * loot * data.multiplier());
				ModData.set(player, ModData.get(player).addEarned(money));
				ModData.setBalance(player, ModData.balance(player) + money);
				Progression.toast(player, Component.translatable("block.digtothecenter.chest"),
						Component.translatable("toast.digtothecenter.money", money), 0xFFFFD447);
				if (player.getRandom().nextDouble() < (data.has(Skill.ARCHAEOLOGIST) ? 0.3 : 0.15)) {
					Progression.randomArtifact(player);
				}
				level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, 20, 0.6, 0.6, 0.6, 0);
				level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 1.0F, 1.0F);
			}
			case CRYSTAL -> {
				haul.finds++;
				haul.count++;
				haul.value += Math.round(layer.value() * 30 * loot);
				haul.xp += 8L * (layer.ordinal() + 1);
				level.sendParticles(ParticleTypes.END_ROD, x, y, z, 15, 0.4, 0.4, 0.4, 0.1);
				level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 1.5F, 1.0F);
			}
			case RELIC -> {
				haul.finds++;
				Progression.randomArtifact(player);
				level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y, z, 40, 0.3, 0.3, 0.3, 0.4);
			}
			case OLD_TNT -> {
				level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
				Effects.later(30, age -> level.sendParticles(ParticleTypes.SMOKE, x, y, z, 2, 0.1, 0.1, 0.1, 0.01),
						() -> explode(player, pos));
			}
			case GAS -> {
				player.addEffect(new MobEffectInstance(MobEffects.POISON, (int) (80 * data.damageFactor()), 0));
				player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1));
				level.sendParticles(ParticleTypes.SNEEZE, x, y, z, 60, 1.2, 1.2, 1.2, 0.02);
				level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.6F);
				player.displayClientMessage(Component.translatable("message.digtothecenter.gas"), true);
			}
			case LAVA -> {
				level.sendParticles(ParticleTypes.LAVA, x, y, z, 30, 0.5, 0.5, 0.5, 0);
				level.playSound(null, pos, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 2.0F, 0.8F);
				if (player.position().distanceToSqr(x, y, z) < 25) {
					player.igniteForSeconds(2);
					player.hurtServer(level, level.damageSources().magic(), (float) (4 * data.damageFactor()));
				}
				player.displayClientMessage(Component.translatable("message.digtothecenter.lava"), true);
			}
		}
	}

	private static void explode(ServerPlayer player, BlockPos pos) {
		if (player.isRemoved() || !Travel.inMine(player)) {
			return;
		}
		ServerLevel level = player.level();
		burst(level, pos, 3);
		if (player.position().distanceToSqr(Vec3.atCenterOf(pos)) < 16) {
			player.hurtServer(level, level.damageSources().magic(), (float) (6 * ModData.get(player).damageFactor()));
		}
		Haul haul = new Haul();
		breakAll(player, Shaft.sphere(new Shaft.Pos(pos.getX(), pos.getY(), pos.getZ()), 3), haul,
				Math.max(Layer.atRow(Shaft.rowOf(pos.getY())).requiredTier(), ModData.get(player).tool()));
		reward(player, haul, false);
	}

	private static final class Haul {
		long count;
		long value;
		long xp;
		long ores;
		long finds;

		void add(ServerPlayer player, MineBlock block) {
			PlayerData data = ModData.get(player);
			long v = block.layer().value();
			if (block.ore()) {
				ores++;
				v = Math.round(v * Layer.ORE_VALUE * (data.has(Skill.ORE_HUNTER) ? 1.5 : 1));
			}
			if (player.getRandom().nextDouble() < data.luckChance()) {
				v *= 5;
			}
			count++;
			value += v;
			xp += block.layer().ordinal() + 1;
		}
	}

	/** direct — сразу в деньги, минуя рюкзак. */
	private static void reward(ServerPlayer player, Haul haul, boolean direct) {
		if (haul.count == 0 && haul.finds == 0) {
			return;
		}
		PlayerData before = ModData.get(player);
		PlayerData after = before.mined(haul.count, haul.xp);
		haul.value = Math.round(haul.value * Bonuses.hit(player));
		long sold = 0;
		if (direct) {
			sold = Economy.sellPrice(after, haul.value);
			ModData.set(player, after.addEarned(sold));
			ModData.setBalance(player, ModData.balance(player) + sold);
			player.displayClientMessage(Component.translatable("message.digtothecenter.converted", sold), true);
		} else {
			after = after.store(haul.count, haul.value);
			if (after.bagCount() >= after.capacity() && after.has(Skill.AUTO_SELL)) {
				sold = Math.round(Economy.sellPrice(after, after.bagValue()) * 0.8);
				after = after.emptyBag().addEarned(sold);
				ModData.set(player, after);
				ModData.setBalance(player, ModData.balance(player) + sold);
				player.displayClientMessage(Component.translatable("message.digtothecenter.autosold", sold), true);
			} else {
				ModData.set(player, after);
				if (after.bagCount() >= after.capacity()) {
					player.displayClientMessage(Component.translatable("message.digtothecenter.bag_full"), true);
				}
			}
		}
		if (after.level() > before.level()) {
			player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.75F, 1.0F);
			Progression.toast(player, Component.translatable("toast.digtothecenter.level", after.level()),
					Component.translatable("toast.digtothecenter.skill_point"), 0xFFC78BFF);
		}
		Progression.advance(player, Contract.Type.BLOCKS, haul.count);
		Progression.advance(player, Contract.Type.ORES, haul.ores);
		Progression.advance(player, Contract.Type.FINDS, haul.finds);
		Progression.advance(player, Contract.Type.SELL, sold);
		Progression.advance(player, Contract.Type.COMBO, Bonuses.combo(player));
	}
}
