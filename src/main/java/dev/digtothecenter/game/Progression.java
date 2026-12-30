package dev.digtothecenter.game;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import dev.digtothecenter.core.Artifact;
import dev.digtothecenter.core.Contract;
import dev.digtothecenter.core.Layer;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.net.Payloads;

/** Задания, артефакты и всплывающие уведомления. */
final class Progression {
	private Progression() {
	}

	static void toast(ServerPlayer player, Component title, Component text, int color) {
		ServerPlayNetworking.send(player, new Payloads.Toast(title, text, color));
	}

	private static Contract next(ServerPlayer player, int serial, List<Contract> taken) {
		Contract.Type[] types = Contract.Type.values();
		int start = player.getRandom().nextInt(types.length);
		for (int i = 0; i < types.length; i++) {
			Contract.Type type = types[(start + i) % types.length];
			if (taken.stream().noneMatch(c -> c.type() == type)) {
				return Contract.generate(type, serial, ModData.get(player).tool());
			}
		}
		return Contract.generate(types[start], serial, ModData.get(player).tool());
	}

	static void ensureContracts(ServerPlayer player) {
		PlayerData data = ModData.get(player);
		List<Contract> list = data.contracts();
		if (list.size() >= Contract.SLOTS) {
			return;
		}
		list = new ArrayList<>(list);
		while (list.size() < Contract.SLOTS) {
			list.add(next(player, data.contractsDone() + list.size(), list));
		}
		ModData.set(player, data.withContracts(list, data.contractsDone()));
	}

	static void advance(ServerPlayer player, Contract.Type type, long amount) {
		if (amount <= 0) {
			return;
		}
		ensureContracts(player);
		PlayerData data = ModData.get(player);
		List<Contract> list = new ArrayList<>(data.contracts());
		for (int i = 0; i < list.size(); i++) {
			Contract old = list.get(i);
			if (old.type() != type) {
				continue;
			}
			Contract updated = old.advance(amount);
			if (updated.equals(old)) {
				return;
			}
			int done = data.contractsDone();
			if (updated.done()) {
				done++;
				list.remove(i);
				list.add(i, next(player, done + Contract.SLOTS, list));
			} else {
				list.set(i, updated);
			}
			ModData.set(player, data.withContracts(list, done));
			if (updated.done()) {
				ModData.setBalance(player, ModData.balance(player) + updated.reward());
				toast(player, Component.translatable("toast.digtothecenter.contract"),
						Component.translatable("toast.digtothecenter.contract_reward", updated.reward()), 0xFF6BE675);
				sound(player, 1.4F);
			}
			return;
		}
	}

	/** Повторный артефакт превращается в деньги. */
	static void grantArtifact(ServerPlayer player, Artifact artifact) {
		PlayerData data = ModData.get(player);
		Component name = Component.translatable("artifact.digtothecenter." + artifact.id());
		if (data.has(artifact)) {
			long money = 400L * Layer.values()[Math.min(data.tool(), Layer.values().length - 1)].value() * (artifact.rarity.ordinal() + 1);
			ModData.setBalance(player, ModData.balance(player) + money);
			toast(player, name, Component.translatable("toast.digtothecenter.duplicate", money), artifact.rarity.color);
			return;
		}
		ModData.set(player, data.addArtifact(artifact));
		toast(player, Component.translatable("toast.digtothecenter.artifact",
				Component.translatable("rarity.digtothecenter." + artifact.rarity.id())), name, artifact.rarity.color);
		sound(player, 0.8F);
	}

	static void randomArtifact(ServerPlayer player) {
		grantArtifact(player, Artifact.drop(player.getRandom().nextDouble(), player.getRandom().nextDouble()));
	}

	private static void sound(ServerPlayer player, float pitch) {
		player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, pitch);
	}
}
