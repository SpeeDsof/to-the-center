package dev.digtothecenter.game;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import dev.digtothecenter.content.MineBlock;
import dev.digtothecenter.content.MineToolItem;
import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Economy;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.ToolTier;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.data.TeamData;
import dev.digtothecenter.net.Payloads;

public final class MineActions {
	private MineActions() {
	}

	/** Обычное ломание блока киркой/буром: награда и соседние блоки по шаблону инструмента. */
	static void onBreak(ServerPlayer player, BlockPos pos, BlockState state) {
		if (!Travel.inMine(player) || player.isCreative() || !(state.getBlock() instanceof MineBlock block)) {
			return;
		}
		if (state.is(ModContent.CORE)) {
			complete(player);
			return;
		}
		if (block.layer() == null) {
			return;
		}
		Haul haul = new Haul();
		haul.add(player, block);
		if (player.getMainHandItem().getItem() instanceof MineToolItem tool
				&& tool.tier().ordinal() <= ModData.get(player).tool()
				&& tool.tier() != ToolTier.SCOOP) {
			breakAll(player, pattern(player, tool.tier(), pos), haul, tool.tier().ordinal());
		}
		reward(player, haul, false);
	}

	/** Способность по правой кнопке. Возвращает true, если есть что ломать. */
	public static boolean useAbility(ServerPlayer player, ToolTier tier) {
		if (!Travel.inMine(player) || player.isCreative() || player.isSpectator()
				|| tier.ordinal() > ModData.get(player).tool()) {
			return false;
		}
		HitResult hit = player.pick(32, 0.0F, false);
		if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
			return false;
		}
		BlockPos p = blockHit.getBlockPos();
		Shaft.Pos target = new Shaft.Pos(p.getX(), p.getY(), p.getZ());
		List<Shaft.Pos> area = switch (tier) {
			case STICKY_BOMB -> Shaft.sphere(target, 2);
			case PLASMA_CUTTER -> Shaft.column(target, 1, 8);
			case BLACK_HOLE -> Shaft.sphere(target, 4);
			case ORBITAL_DRILL -> Shaft.slab(target.y(), 4);
			default -> List.of();
		};
		ServerLevel level = player.level();
		if (area.stream().noneMatch(q -> level.getBlockState(new BlockPos(q.x(), q.y(), q.z())).getBlock() instanceof MineBlock block
				&& block.requiredTier() <= tier.ordinal())) {
			return false;
		}
		boolean direct = tier == ToolTier.BLACK_HOLE || tier == ToolTier.ORBITAL_DRILL;
		PlayerData data = ModData.get(player);
		if (!direct && data.bagCount() >= data.capacity()) {
			player.displayClientMessage(Component.translatable("message.digtothecenter.bag_full"), true);
			return false;
		}
		Haul haul = new Haul();
		Effects.ability(player, tier, p, area, part -> breakAll(player, part, haul, tier.ordinal()), () -> {
			if (haul.core) {
				complete(player);
			}
			if (haul.count > 0) {
				reward(player, haul, direct);
			}
		});
		return true;
	}

	/** 3x3 поперёк взгляда; бур и выше — два слоя в глубину. */
	private static List<Shaft.Pos> pattern(ServerPlayer player, ToolTier tier, BlockPos pos) {
		int depth = 1;
		if (Math.abs(player.getXRot()) > 45) {
			return Shaft.column(new Shaft.Pos(pos.getX(), pos.getY(), pos.getZ()), 1, depth);
		}
		Direction forward = player.getDirection();
		Direction side = forward.getClockWise();
		List<Shaft.Pos> result = new java.util.ArrayList<>();
		for (int d = 0; d < depth; d++) {
			for (int a = -1; a <= 1; a++) {
				for (int b = -1; b <= 1; b++) {
					BlockPos q = pos.relative(forward, d).relative(side, a).above(b);
					if (Shaft.isMineable(q.getX(), q.getY(), q.getZ())) {
						result.add(new Shaft.Pos(q.getX(), q.getY(), q.getZ()));
					}
				}
			}
		}
		return result;
	}

	private static void breakAll(ServerPlayer player, List<Shaft.Pos> area, Haul haul, int tier) {
		ServerLevel level = player.level();
		for (Shaft.Pos p : area) {
			BlockPos pos = new BlockPos(p.x(), p.y(), p.z());
			if (level.getBlockState(pos).getBlock() instanceof MineBlock block && block.requiredTier() <= tier) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				if (block.layer() != null) {
					haul.add(player, block);
				} else if (level.getBlockState(pos).isAir()) {
					haul.core |= block == ModContent.CORE;
				}
			}
		}
	}

	private static final class Haul {
		long count;
		long value;
		long xp;
		boolean core;

		void add(ServerPlayer player, MineBlock block) {
			long v = block.layer().value() * (block.ore() ? dev.digtothecenter.core.Layer.ORE_VALUE : 1);
			if (player.getRandom().nextDouble() < ModData.get(player).luckChance()) {
				v *= 5;
			}
			count++;
			value += v;
			xp += block.layer().ordinal() + 1;
		}
	}

	/** direct — сразу в деньги, минуя рюкзак. */
	private static void reward(ServerPlayer player, Haul haul, boolean direct) {
		PlayerData before = ModData.get(player);
		PlayerData after = before.mined(haul.count, haul.xp);
		haul.value = Math.round(haul.value * Bonuses.hit(player));
		if (direct) {
			long gain = Economy.sellPrice(after, haul.value);
			ModData.set(player, after.addEarned(gain));
			ModData.setBalance(player, ModData.balance(player) + gain);
			player.displayClientMessage(Component.translatable("message.digtothecenter.converted", gain), true);
		} else {
			after = after.store(haul.count, haul.value);
			ModData.set(player, after);
			if (after.bagCount() >= after.capacity()) {
				player.displayClientMessage(Component.translatable("message.digtothecenter.bag_full"), true);
			}
		}
		if (after.level() > before.level()) {
			player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.75F, 1.0F);
		}
	}

	private static void complete(ServerPlayer finisher) {
		MinecraftServer server = finisher.level().getServer();
		TeamData team = ModData.team(server);
		if (team.completed()) {
			return;
		}
		ModData.setTeam(server, team.withCompleted().withDeepest(Shaft.CHAMBER_ROW));
		server.getPlayerList().broadcastSystemMessage(
				Component.translatable("message.digtothecenter.victory", finisher.getScoreboardName()), false);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			PlayerData data = ModData.get(player);
			ServerPlayNetworking.send(player, new Payloads.Victory(data.earned(), data.blocksMined(), data.level()));
		}
	}
}
