package dev.digtothecenter.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.core.PlayerProgress;

/** Прогресс хранится в данных самого игрока, поэтому у каждого он свой. */
public final class ModAttachments {
	private static final Codec<PlayerProgress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.INT.optionalFieldOf("level", 1).forGetter(PlayerProgress::level),
			Codec.LONG.optionalFieldOf("xp", 0L).forGetter(PlayerProgress::xp),
			Codec.INT.optionalFieldOf("upgrade_points", 0).forGetter(PlayerProgress::upgradePoints),
			Codec.LONG.optionalFieldOf("blocks_mined", 0L).forGetter(PlayerProgress::blocksMined),
			Codec.INT.optionalFieldOf("max_depth", 0).forGetter(PlayerProgress::maxDepth)
	).apply(instance, PlayerProgress::new));

	public static final AttachmentType<PlayerProgress> PROGRESS = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(DigToTheCenter.MOD_ID, "progress"),
			builder -> builder
					.persistent(CODEC)
					.copyOnDeath()
					.syncWith(ByteBufCodecs.fromCodec(CODEC), AttachmentSyncPredicate.targetOnly())
	);

	private ModAttachments() {
	}

	public static PlayerProgress get(AttachmentTarget player) {
		return player.getAttachedOrElse(PROGRESS, PlayerProgress.NEW);
	}

	public static void set(AttachmentTarget player, PlayerProgress progress) {
		player.setAttached(PROGRESS, progress);
	}

	/** Обращение к классу при запуске регистрирует вложение. */
	public static void initialize() {
	}
}
