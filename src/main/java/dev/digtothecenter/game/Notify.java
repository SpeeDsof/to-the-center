package dev.digtothecenter.game;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import dev.digtothecenter.net.Payloads;

/** Всплывающие карточки у игрока. */
final class Notify {
	private Notify() {
	}

	static void toast(ServerPlayer player, Component title, Component text, int color) {
		ServerPlayNetworking.send(player, new Payloads.Toast(title, text, color));
	}

	/** Карточка события: event.digtothecenter.id и .desc. */
	static void event(ServerPlayer player, String id, int color) {
		toast(player, Component.translatable("event.digtothecenter." + id),
				Component.translatable("event.digtothecenter." + id + ".desc"), color);
	}
}
