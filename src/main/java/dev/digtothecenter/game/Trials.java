package dev.digtothecenter.game;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Offering;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.Zone;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.data.TeamData;

/** Испытания печатей: волны врагов в зале, после них открывается путь вниз. */
public final class Trials {
	private static final String TAG = "dttc_trial";
	private static final int PEACEFUL_TICKS = 20 * 20;

	private static MinecraftServer owner;
	private static ServerBossEvent bar;
	private static int zone = -1;
	private static int wave;
	private static int waveSize;
	private static int age;
	private static int empty;

	private Trials() {
	}

	/** Волны своей зоны: у каждой печати другие враги. */
	private static List<List<EntityType<? extends Mob>>> waves(int zone) {
		return switch (zone) {
			case 0 -> List.of(mobs(EntityType.ZOMBIE, 3), mobs(EntityType.ZOMBIE, 5));
			case 1 -> List.of(mobs(EntityType.SPIDER, 3), mobs(EntityType.SKELETON, 4));
			case 2 -> List.of(mobs(EntityType.SILVERFISH, 8), mobs(EntityType.CAVE_SPIDER, 4), mobs(EntityType.WITCH, 2));
			case 3 -> List.of(mobs(EntityType.VINDICATOR, 3), mobs(EntityType.RAVAGER, 1));
			case 4 -> List.of(mobs(EntityType.STRAY, 4), mobs(EntityType.WITHER_SKELETON, 4));
			default -> List.of(mobs(EntityType.BLAZE, 3), mobs(EntityType.MAGMA_CUBE, 5), mobs(EntityType.WITHER_SKELETON, 5));
		};
	}

	private static List<EntityType<? extends Mob>> mobs(EntityType<? extends Mob> type, int count) {
		List<EntityType<? extends Mob>> list = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			list.add(type);
		}
		return list;
	}

	public static boolean active() {
		return zone >= 0;
	}

	/** Правый клик по алтарю. */
	public static void start(ServerPlayer player, BlockPos altar) {
		if (!Travel.inMine(player)) {
			return;
		}
		MinecraftServer server = player.level().getServer();
		TeamData team = ModData.team(server);
		int here = Shaft.zoneOf(Shaft.rowOf(altar.getY()));
		if (active() || here != team.opened()) {
			return;
		}
		if (team.shards() < 3) {
			player.displayClientMessage(Component.translatable("message.digtothecenter.need_shards", 3 - team.shards()), true);
			return;
		}
		Zone sealed = Zone.byIndex(here);
		List<PlayerData> wallet = wallet(server);
		if (!Offering.ready(wallet, sealed)) {
			player.displayClientMessage(Component.translatable("message.digtothecenter.need_offering",
					Offering.total(wallet, sealed.common()), Offering.COMMON,
					Component.translatable("ore.digtothecenter." + sealed.common().id),
					Offering.total(wallet, sealed.rare()), Offering.RARE,
					Component.translatable("ore.digtothecenter." + sealed.rare().id)), true);
			return;
		}
		owner = server;
		zone = here;
		wave = -1;
		waveSize = 0;
		age = 0;
		empty = 0;
		bar = new ServerBossEvent(Component.translatable("boss.digtothecenter.trial", zone + 1),
				BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
		for (ServerPlayer other : player.level().players()) {
			Notify.event(other, "trial", 0xFFFF7A30);
		}
		Effects.sound(player.level(), altar, SoundEvents.END_PORTAL_SPAWN, 0.6F, 1.4F);
	}

	private static List<PlayerData> wallet(MinecraftServer server) {
		return server.getPlayerList().getPlayers().stream().map(ModData::get).toList();
	}

	static void reset() {
		if (bar != null) {
			bar.removeAllPlayers();
		}
		bar = null;
		zone = -1;
	}

	private static AABB hall() {
		double y = Shaft.yOf(Shaft.altarRow(zone));
		return new AABB(-Shaft.RADIUS - 1, y - 1, -Shaft.RADIUS - 1, Shaft.RADIUS + 2, y + Shaft.ZONE_HALL + 2, Shaft.RADIUS + 2);
	}

	private static void clearMobs(ServerLevel level) {
		level.getEntitiesOfClass(Mob.class, hall().inflate(2), m -> m.getTags().contains(TAG)).forEach(Entity::discard);
	}

	static void tick(MinecraftServer server) {
		if (owner != server) {
			reset();
			owner = server;
		}
		if (!active()) {
			return;
		}
		ServerLevel level = server.getLevel(DigToTheCenter.MINE);
		if (level == null) {
			reset();
			return;
		}
		List<ServerPlayer> players = level.players().stream()
				.filter(p -> !p.isSpectator() && Shaft.zoneOf(Shaft.rowOf((int) Math.floor(p.getY()))) == zone
						&& Shaft.depthOf(p.getY()) > 0)
				.toList();
		if (players.isEmpty()) {
			if (++empty > 160) {
				clearMobs(level);
				reset();
			}
			return;
		}
		empty = 0;
		players.forEach(bar::addPlayer);
		for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
			if (!players.contains(player)) {
				bar.removePlayer(player);
			}
		}
		age++;
		// На мирной сложности врагов нет: печать нужно просто удержать.
		if (level.getDifficulty() == Difficulty.PEACEFUL) {
			bar.setProgress(1 - (float) age / PEACEFUL_TICKS);
			if (age >= PEACEFUL_TICKS) {
				open(server, level, players);
			}
			return;
		}
		if (age % 10 != 0) {
			return;
		}
		int alive = level.getEntitiesOfClass(Mob.class, hall().inflate(2), m -> m.getTags().contains(TAG) && m.isAlive()).size();
		List<List<EntityType<? extends Mob>>> waves = waves(zone);
		if (alive == 0 && age > 40) {
			if (++wave >= waves.size()) {
				open(server, level, players);
				return;
			}
			waveSize = spawn(level, waves.get(wave), players.size());
		}
		bar.setName(Component.translatable("boss.digtothecenter.wave", zone + 1, Math.max(1, wave + 1), waves.size()));
		bar.setProgress(waveSize == 0 ? 1 : Math.clamp((float) alive / waveSize, 0, 1));
	}

	private static int spawn(ServerLevel level, List<EntityType<? extends Mob>> types, int players) {
		RandomSource random = level.getRandom();
		int count = (int) Math.round(types.size() * (1 + 0.6 * (players - 1)));
		int spawned = 0;
		int y = Shaft.yOf(Shaft.altarRow(zone));
		for (int i = 0; i < count; i++) {
			Mob mob = types.get(i % types.size()).create(level, EntitySpawnReason.COMMAND);
			if (mob == null) {
				continue;
			}
			// По краям зала, подальше от алтаря.
			double angle = random.nextDouble() * Math.PI * 2;
			BlockPos pos = BlockPos.containing(0.5 + Math.cos(angle) * 5, y, 0.5 + Math.sin(angle) * 5);
			mob.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
			mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.COMMAND, null);
			mob.setPersistenceRequired();
			mob.addTag(TAG);
			level.addFreshEntity(mob);
			Effects.puff(level, ParticleTypes.SOUL_FIRE_FLAME, mob.position().add(0, 1, 0), 15, 0.4, 0.03);
			spawned++;
		}
		Effects.sound(level, new BlockPos(0, y, 0), SoundEvents.BEACON_ACTIVATE, 1.0F, 0.5F);
		return spawned;
	}

	/** Открывает пролом в печати и раздаёт награды. */
	private static void open(MinecraftServer server, ServerLevel level, List<ServerPlayer> players) {
		int done = zone;
		clearMobs(level);
		reset();
		for (int row = Shaft.altarRow(done); row < Shaft.sealRow(done) + Shaft.ZONE_SEAL; row++) {
			for (int x = -2; x <= 2; x++) {
				for (int z = -2; z <= 2; z++) {
					level.setBlock(new BlockPos(x, Shaft.yOf(row), z), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				}
			}
		}
		// Бортик, чтобы не свалиться случайно.
		for (int i = -3; i <= 3; i++) {
			for (int[] p : new int[][] {{i, -3}, {i, 3}, {-3, i}, {3, i}}) {
				level.setBlock(new BlockPos(p[0], Shaft.yOf(Shaft.altarRow(done)), p[1]),
						ModContent.GLOW.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
		Vec3 at = new Vec3(0.5, Shaft.yOf(Shaft.altarRow(done)) + 1, 0.5);
		Effects.puff(level, ParticleTypes.EXPLOSION_EMITTER, at, 3, 1.5, 0);
		Effects.puff(level, ParticleTypes.TOTEM_OF_UNDYING, at, 150, 2.0, 0.4);
		ModData.setTeam(server, ModData.team(server).withOpened(done + 1));
		// Плата берётся только после победы: проигранное испытание ничего не стоит.
		List<ServerPlayer> all = server.getPlayerList().getPlayers();
		List<PlayerData> paid = Offering.pay(wallet(server), Zone.byIndex(done));
		for (int i = 0; i < all.size(); i++) {
			ModData.set(all.get(i), paid.get(i));
		}
		long money = Zone.byIndex(done).rockValue * 400L;
		for (ServerPlayer player : players) {
			ModData.set(player, ModData.get(player).addPick(new java.util.Random()).addEarned(money));
			ModData.setBalance(player, ModData.balance(player) + money);
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			Notify.event(player, done == 5 ? "core_open" : "seal_open", 0xFF6BE675);
		}
		Effects.sound(level, BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 0.6F);
	}
}
