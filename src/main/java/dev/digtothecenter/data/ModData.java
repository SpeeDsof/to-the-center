package dev.digtothecenter.data;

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
			Codec.LONG.optionalFieldOf("xp", 0L).forGetter(PlayerData::xp),
			Codec.INT.optionalFieldOf("level", 1).forGetter(PlayerData::level),
			Codec.LONG.optionalFieldOf("blocks_mined", 0L).forGetter(PlayerData::blocksMined),
			Codec.LONG.optionalFieldOf("bag_count", 0L).forGetter(PlayerData::bagCount),
			Codec.LONG.optionalFieldOf("bag_value", 0L).forGetter(PlayerData::bagValue),
			Codec.INT.optionalFieldOf("tool", 0).forGetter(PlayerData::tool),
			Codec.INT.listOf().optionalFieldOf("upgrades", java.util.List.of()).forGetter(PlayerData::upgrades),
			Codec.LONG.optionalFieldOf("skills", 0L).forGetter(PlayerData::skills),
			Codec.INT.optionalFieldOf("artifacts", 0).forGetter(PlayerData::artifacts),
			Codec.INT.optionalFieldOf("prestige", 0).forGetter(PlayerData::prestige),
			Codec.INT.optionalFieldOf("era", 0).forGetter(PlayerData::era),
			Codec.LONG.listOf().optionalFieldOf("contracts", java.util.List.of()).forGetter(PlayerData::contractData),
			Codec.INT.optionalFieldOf("contracts_done", 0).forGetter(PlayerData::contractsDone)
	).apply(i, PlayerData::new));

	private static final Codec<TeamData> TEAM_CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.optionalFieldOf("next_row", -1).forGetter(TeamData::nextRow),
			Codec.INT.optionalFieldOf("deepest", 0).forGetter(TeamData::deepest),
			Codec.BOOL.optionalFieldOf("completed", false).forGetter(TeamData::completed),
			Codec.LONG.optionalFieldOf("money", 0L).forGetter(TeamData::money),
			Codec.INT.optionalFieldOf("era", 0).forGetter(TeamData::era),
			Codec.INT.optionalFieldOf("version", 0).forGetter(TeamData::version)
	).apply(i, TeamData::new));

	private static final Codec<HudView> VIEW_CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.fieldOf("balance").forGetter(HudView::balance),
			Codec.INT.fieldOf("team_depth").forGetter(HudView::teamDepth),
			Codec.INT.fieldOf("combo").forGetter(HudView::combo),
			Codec.INT.fieldOf("rush_seconds").forGetter(HudView::rushSeconds),
			Codec.INT.fieldOf("heat").forGetter(HudView::heat),
			Codec.BOOL.fieldOf("completed").forGetter(HudView::completed)
	).apply(i, HudView::new));

	public static final AttachmentType<PlayerData> PLAYER = AttachmentRegistry.create(
			DigToTheCenter.id("player"),
			b -> b.persistent(PLAYER_CODEC).copyOnDeath()
					.syncWith(ByteBufCodecs.fromCodec(PLAYER_CODEC), AttachmentSyncPredicate.targetOnly()));

	public static final AttachmentType<HudView> VIEW = AttachmentRegistry.create(
			DigToTheCenter.id("view"),
			b -> b.syncWith(ByteBufCodecs.fromCodec(VIEW_CODEC), AttachmentSyncPredicate.targetOnly()));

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
