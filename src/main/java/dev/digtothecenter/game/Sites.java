package dev.digtothecenter.game;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.content.MineBlock;
import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.Site;
import dev.digtothecenter.core.Vault;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.data.TeamData;
import dev.digtothecenter.mob.MineMob;
import dev.digtothecenter.mob.MobKind;
import dev.digtothecenter.mob.ModMobs;

/** Кузницы и святилища: бой со стражем и выдача инструмента или способности всей команде. */
public final class Sites {
	private static final String TAG = "dttc_guard";

	private static final class Fight {
		final MineMob guardian;
		final BlockPos pos;
		final ServerBossEvent bar;
		int empty;

		Fight(MineMob guardian, BlockPos pos, ServerBossEvent bar) {
			this.guardian = guardian;
			this.pos = pos;
			this.bar = bar;
		}
	}

	private static final Map<Site, Fight> FIGHTS = new HashMap<>();
	private static MinecraftServer owner;

	private Sites() {
	}

	static void reset() {
		FIGHTS.values().forEach(f -> {
			f.bar.removeAllPlayers();
			f.guardian.discard();
		});
		FIGHTS.clear();
	}

	/** Правый клик по постаменту. */
	public static void touch(ServerPlayer player, BlockPos pos) {
		if (!Travel.inMine(player)) {
			return;
		}
		MinecraftServer server = player.level().getServer();
		TeamData team = ModData.team(server);
		int row = Shaft.rowOf(pos.getY());
		int zone = Shaft.zoneOf(row);
		if (zone >= 6 || team.needsBuild()) {
			return;
		}
		Site site = null;
		for (Vault vault : ShaftGenerator.layout(team.seed(), zone).vaults()) {
			if (vault.row() == row - zone * Shaft.ZONE_HEIGHT && vault.x() == pos.getX() && vault.z() == pos.getZ()) {
				site = vault.site();
			}
		}
		if (site == null || site.claimed(team.claimed())) {
			return;
		}
		ServerLevel level = player.level();
		if (level.getDifficulty() == Difficulty.PEACEFUL) {
			claim(server, level, site, pos);
			return;
		}
		if (FIGHTS.containsKey(site)) {
			return;
		}
		carve(level, pos);
		double x = pos.getX() + (pos.getX() > 0 ? -2.5 : 3.5);
		MineMob guardian = ModMobs.spawn(level, MobKind.GOLEM, x, pos.getY(), pos.getZ() + 0.5, zone, 1.8, TAG);
		if (guardian == null) {
			return;
		}
		Component name = Component.translatable(site.forge() ? "entity.digtothecenter.forge_guard" : "entity.digtothecenter.shrine_guard");
		guardian.setCustomName(name);
		for (int i = 0; i < 2 + zone / 2; i++) {
			double angle = i * Math.PI * 2 / (2 + zone / 2);
			MobKind kind = zone >= 2 && i % 2 == 1 ? MobKind.WRAITH : MobKind.CRAWLER;
			ModMobs.spawn(level, kind, pos.getX() + 0.5 + Math.cos(angle) * 3, pos.getY() + 0.2, pos.getZ() + 0.5 + Math.sin(angle) * 3,
					zone, 1, TAG);
		}
		FIGHTS.put(site, new Fight(guardian, pos,
				new ServerBossEvent(name, BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10)));
		Effects.puff(level, ParticleTypes.SOUL_FIRE_FLAME, Vec3.atCenterOf(pos), 60, 2, 0.05);
		Effects.sound(level, pos, SoundEvents.END_PORTAL_SPAWN, 0.5F, 1.6F);
		Notify.event(player, "guard", 0xFFC78BFF);
	}

	/** Комната расширяется для боя: убирается порода и стены склепа, руда остаётся колоннами. */
	private static void carve(ServerLevel level, BlockPos center) {
		for (int dx = -5; dx <= 5; dx++) {
			for (int dz = -5; dz <= 5; dz++) {
				for (int h = 0; h <= 3; h++) {
					BlockPos p = center.offset(dx, h, dz);
					if (!p.equals(center) && Shaft.isInside(p.getX(), p.getY(), p.getZ())
							&& level.getBlockState(p).getBlock() instanceof MineBlock block
							&& (block.kind() == MineBlock.Kind.ROCK || block.kind() == MineBlock.Kind.VAULT
									|| block.kind() == MineBlock.Kind.HAZARD)) {
						level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
					}
				}
			}
		}
	}

	static void claim(MinecraftServer server, ServerLevel level, Site site, BlockPos pos) {
		ModData.setTeam(server, ModData.team(server).withClaimed(ModData.team(server).claimed() | site.bit()));
		apply(server);
		if (pos != null) {
			level.setBlock(pos, ModContent.GLOW.defaultBlockState(), Block.UPDATE_ALL);
			Vec3 at = Vec3.atCenterOf(pos).add(0, 1, 0);
			Effects.puff(level, ParticleTypes.TOTEM_OF_UNDYING, at, 120, 1.0, 0.4);
			Effects.sound(level, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 1.0F);
		}
		Component what = site.forge() ? Component.translatable("item.digtothecenter." + site.tool.id)
				: Component.translatable("ability.digtothecenter.level", Component.translatable("ability.digtothecenter." + site.ability.id), site.level);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			Notify.toast(player, Component.translatable("site.digtothecenter." + site.id()),
					Component.translatable("toast.digtothecenter.got", what), site.forge() ? 0xFFFFD447 : 0xFFC78BFF);
		}
	}

	/** Раздаёт всем то, что команда уже добыла. */
	static void apply(MinecraftServer server) {
		int mask = ModData.team(server).claimed();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			var data = ModData.get(player);
			var next = data.withSites(mask);
			if (!next.equals(data)) {
				ModData.set(player, next);
				if (Travel.inMine(player)) {
					Travel.giveTool(player);
				}
			}
		}
	}

	static void tick(MinecraftServer server) {
		if (owner != server) {
			owner = server;
			FIGHTS.clear();
		}
		ServerLevel level = server.getLevel(DigToTheCenter.MINE);
		if (level == null || FIGHTS.isEmpty()) {
			return;
		}
		for (var entry : List.copyOf(FIGHTS.entrySet())) {
			Fight fight = entry.getValue();
			MineMob guardian = fight.guardian;
			if (guardian.isDeadOrDying()) {
				fight.bar.removeAllPlayers();
				FIGHTS.remove(entry.getKey());
				clear(level, fight.pos);
				claim(server, level, entry.getKey(), fight.pos);
				continue;
			}
			AABB area = new AABB(fight.pos).inflate(20);
			List<ServerPlayer> near = level.players().stream().filter(p -> !p.isSpectator() && area.contains(p.position())).toList();
			if (guardian.isRemoved() || near.isEmpty() && ++fight.empty > 200) {
				fight.bar.removeAllPlayers();
				guardian.discard();
				clear(level, fight.pos);
				FIGHTS.remove(entry.getKey());
				continue;
			}
			if (!near.isEmpty()) {
				fight.empty = 0;
			}
			fight.bar.setProgress(Math.clamp(guardian.getHealth() / guardian.getMaxHealth(), 0, 1));
			near.forEach(fight.bar::addPlayer);
			for (ServerPlayer player : List.copyOf(fight.bar.getPlayers())) {
				if (!near.contains(player)) {
					fight.bar.removePlayer(player);
				}
			}
		}
	}

	private static void clear(ServerLevel level, BlockPos pos) {
		level.getEntitiesOfClass(MineMob.class, new AABB(pos).inflate(20), m -> m.getTags().contains(TAG))
				.forEach(Entity::discard);
	}
}
