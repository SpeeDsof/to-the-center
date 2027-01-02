package dev.digtothecenter.data;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.core.PlayerData;

public final class ModData {
	private static final Codec<PlayerData> PLAYER_CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.optionalFieldOf("money", 0L).forGetter(PlayerData::money),
			Codec.LONG.optionalFieldOf("earned", 0L).forGetter(PlayerData::earned),
			Codec.LONG.optionalFieldOf("blocks", 0L).forGetter(PlayerData::blocks),
			Codec.INT.optionalFieldOf("tool", 0).forGetter(PlayerData::tool),
			Codec.INT.listOf().optionalFieldOf("gear", List.of()).forGetter(PlayerData::gear),
			Codec.INT.listOf().optionalFieldOf("abilities", List.of()).forGetter(PlayerData::abilities),
			Codec.INT.listOf().optionalFieldOf("bag", List.of()).forGetter(PlayerData::bag),
			Codec.INT.listOf().optionalFieldOf("stash", List.of()).forGetter(PlayerData::stash),
			Codec.LONG.optionalFieldOf("relics", 0L).forGetter(PlayerData::relics),
			Codec.INT.optionalFieldOf("picks", 0).forGetter(PlayerData::picks),
			Codec.INT.listOf().optionalFieldOf("offer", List.of()).forGetter(PlayerData::offer),
			Codec.INT.optionalFieldOf("run", 0).forGetter(PlayerData::run)
	).apply(i, PlayerData::new));

	private static final Codec<TeamData> TEAM_CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.optionalFieldOf("next_row", -1).forGetter(TeamData::nextRow),
			Codec.INT.optionalFieldOf("run", 0).forGetter(TeamData::run),
			Codec.INT.optionalFieldOf("opened", 0).forGetter(TeamData::opened),
			Codec.INT.optionalFieldOf("shards", 0).forGetter(TeamData::shards),
			Codec.BOOL.optionalFieldOf("core_dead", false).forGetter(TeamData::coreDead),
			Codec.LONG.optionalFieldOf("money", 0L).forGetter(TeamData::money),
			Codec.INT.optionalFieldOf("play_seconds", 0).forGetter(TeamData::playSeconds),
			Codec.INT.optionalFieldOf("deepest", 0).forGetter(TeamData::deepest),
			Codec.INT.optionalFieldOf("version", 0).forGetter(TeamData::version),
			Codec.LONG.optionalFieldOf("seed", 0L).forGetter(TeamData::seed),
			Codec.INT.optionalFieldOf("claimed", 0).forGetter(TeamData::claimed),
			Codec.LONG.optionalFieldOf("jackpot", 0L).forGetter(TeamData::jackpot)
	).apply(i, TeamData::new));

	private static final Codec<HudView.Target> TARGET_CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("distance").forGetter(HudView.Target::distance),
			Codec.INT.fieldOf("angle").forGetter(HudView.Target::angle),
			Codec.INT.fieldOf("dy").forGetter(HudView.Target::dy),
			Codec.INT.fieldOf("id").forGetter(HudView.Target::id)
	).apply(i, HudView.Target::new));

	private static final Codec<HudView> VIEW_CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.fieldOf("balance").forGetter(HudView::balance),
			Codec.INT.fieldOf("opened").forGetter(HudView::opened),
			Codec.INT.fieldOf("shards").forGetter(HudView::shards),
			TARGET_CODEC.fieldOf("shard").forGetter(HudView::shard),
			TARGET_CODEC.fieldOf("site").forGetter(HudView::site),
			Codec.INT.fieldOf("combo").forGetter(HudView::combo),
			Codec.INT.fieldOf("rush").forGetter(HudView::rushSeconds),
			Codec.INT.fieldOf("heat").forGetter(HudView::heat),
			Codec.INT.listOf().fieldOf("cooldowns").forGetter(HudView::cooldowns),
			Codec.BOOL.fieldOf("core_dead").forGetter(HudView::coreDead),
			Codec.INT.fieldOf("offered_common").forGetter(HudView::offeredCommon),
			Codec.INT.fieldOf("offered_rare").forGetter(HudView::offeredRare),
			Codec.INT.fieldOf("claimed").forGetter(HudView::claimed),
			Codec.LONG.fieldOf("jackpot").forGetter(HudView::jackpot)
	).apply(i, HudView::new));

	public static final AttachmentType<PlayerData> PLAYER = AttachmentRegistry.create(
			DigToTheCenter.id("player"),
			b -> b.persistent(PLAYER_CODEC).copyOnDeath()
					.syncWith(ByteBufCodecs.fromCodec(PLAYER_CODEC), AttachmentSyncPredicate.targetOnly()));

	public static final AttachmentType<HudView> VIEW = AttachmentRegistry.create(
			DigToTheCenter.id("view"),
			b -> b.syncWith(ByteBufCodecs.fromCodec(VIEW_CODEC), AttachmentSyncPredicate.targetOnly()));

	/** Место в шахте, откуда игрок поднялся: туда можно вернуться. */
	public static final AttachmentType<Vec3> FACE_POS = AttachmentRegistry.create(
			DigToTheCenter.id("face_pos"),
			b -> b.persistent(Vec3.CODEC).copyOnDeath());

	/** Куда вернуть игрока по /dtc leave. */
	public static final AttachmentType<Vec3> RETURN_POS = AttachmentRegistry.create(
			DigToTheCenter.id("return_pos"),
			b -> b.persistent(Vec3.CODEC).copyOnDeath());

	private static final AttachmentType<TeamData> TEAM = AttachmentRegistry.create(
			DigToTheCenter.id("team"),
			b -> b.persistent(TEAM_CODEC));

	private ModData() {
	}

	public static void initialize() {
	}

	public static PlayerData get(AttachmentTarget player) {
		return player.getAttachedOrElse(PLAYER, PlayerData.NEW);
	}

	public static void set(AttachmentTarget player, PlayerData data) {
		player.setAttached(PLAYER, data);
	}

	public static TeamData team(MinecraftServer server) {
		return ((AttachmentTarget) server.overworld()).getAttachedOrElse(TEAM, TeamData.NEW);
	}

	public static void setTeam(MinecraftServer server, TeamData data) {
		((AttachmentTarget) server.overworld()).setAttached(TEAM, data);
	}

	/** Личный или общий баланс — в зависимости от конфига. */
	public static long balance(ServerPlayer player) {
		return Config.sharedBudget() ? team(player.level().getServer()).money() : get(player).money();
	}

	public static void setBalance(ServerPlayer player, long amount) {
		if (Config.sharedBudget()) {
			MinecraftServer server = player.level().getServer();
			setTeam(server, team(server).withMoney(amount));
		} else {
			set(player, get(player).withMoney(amount));
		}
	}
}
