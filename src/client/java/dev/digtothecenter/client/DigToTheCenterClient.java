package dev.digtothecenter.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.network.chat.Component;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Ability;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.net.Payloads;

public class DigToTheCenterClient implements ClientModInitializer {
	private static final KeyMapping[] CAST = new KeyMapping[Ability.values().length];
	private static String offered = "";

	/** Название клавиши способности с учётом переназначения. */
	static Component abilityKey(Ability ability) {
		return CAST[ability.ordinal()].getTranslatedKeyMessage();
	}

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(DigToTheCenter.id("main"));
		CAST[0] = key("dynamite", InputConstants.KEY_Z, category);
		CAST[1] = key("laser", InputConstants.KEY_X, category);
		CAST[2] = key("black_hole", InputConstants.KEY_C, category);
		CAST[3] = key("lightning", InputConstants.KEY_B, category);
		MobRender.register();
		KeyMapping surface = key("surface", InputConstants.KEY_U, category);
		KeyMapping face = key("face", InputConstants.KEY_V, category);
		KeyMapping relic = key("relic", InputConstants.KEY_R, category);
		KeyMapping toggleHud = key("toggle_hud", InputConstants.KEY_H, category);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			boolean mine = client.player != null && client.player.level().dimension() == DigToTheCenter.MINE;
			for (int i = 0; i < CAST.length; i++) {
				while (CAST[i].consumeClick()) {
					if (mine && client.screen == null) {
						send("cast", i);
					}
				}
			}
			while (surface.consumeClick()) {
				if (mine) {
					send("surface", 0);
				}
			}
			while (face.consumeClick()) {
				if (mine) {
					send("face", 0);
				}
			}
			while (toggleHud.consumeClick()) {
				Hud.toggle();
			}
			boolean wantsRelic = false;
			while (relic.consumeClick()) {
				wantsRelic = true;
			}
			if (mine && client.screen == null) {
				PlayerData data = ModData.get(client.player);
				String offer = data.picks() > 0 ? data.picks() + ":" + data.offer() + data.relics() : "";
				// Само окно открывается один раз на каждый новый набор, дальше по клавише.
				if (!offer.isEmpty() && (wantsRelic || !offer.equals(offered))) {
					offered = offer;
					client.setScreen(new RelicScreen());
				}
			}
		});

		BlockRenderLayerMap.putBlock(ModContent.WHEEL, ChunkSectionLayer.CUTOUT);
		ClientPlayNetworking.registerGlobalReceiver(Payloads.OpenWheel.TYPE,
				(payload, context) -> context.client().setScreen(new WheelScreen()));
		ClientPlayNetworking.registerGlobalReceiver(Payloads.WheelResult.TYPE, (payload, context) -> {
			if (context.client().screen instanceof WheelScreen wheel) {
				wheel.spin(payload.sector(), payload.bet(), payload.win(), payload.prize(), payload.extra());
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Payloads.GambleResult.TYPE, (payload, context) -> {
			if (context.client().screen instanceof WheelScreen wheel) {
				wheel.gambled(payload.won(), payload.amount(), payload.again());
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Payloads.OpenShop.TYPE,
				(payload, context) -> context.client().setScreen(new ForgeScreen()));
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Notice.TYPE, (payload, context) -> {
			if (context.client().screen instanceof ForgeScreen forge) {
				forge.showNotice(payload.text());
			} else if (context.client().screen instanceof WheelScreen wheel) {
				wheel.showNotice(payload.text());
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Victory.TYPE, (payload, context) -> context.client()
				.setScreen(new VictoryScreen(payload.earned(), payload.blocks(), payload.seconds(), payload.relics())));
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Toast.TYPE,
				(payload, context) -> Toasts.add(payload.title(), payload.text(), payload.color()));

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, DigToTheCenter.id("depth_hud"), Hud::render);
	}

	private static KeyMapping key(String name, int code, KeyMapping.Category category) {
		return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.digtothecenter." + name,
				InputConstants.Type.KEYSYM, code, category));
	}

	private static void send(String action, int arg) {
		ClientPlayNetworking.send(new Payloads.Action(action, arg));
	}
}
