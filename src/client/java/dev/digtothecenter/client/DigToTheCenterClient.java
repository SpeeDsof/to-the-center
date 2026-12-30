package dev.digtothecenter.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.net.Payloads;

public class DigToTheCenterClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(DigToTheCenter.id("main"));
		KeyMapping toggleHud = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.digtothecenter.toggle_hud", InputConstants.Type.KEYSYM, InputConstants.KEY_H, category));
		KeyMapping surface = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.digtothecenter.surface", InputConstants.Type.KEYSYM, InputConstants.KEY_U, category));

		KeyMapping journal = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.digtothecenter.journal", InputConstants.Type.KEYSYM, InputConstants.KEY_J, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (journal.consumeClick()) {
				if (client.player != null && client.screen == null && client.player.level().dimension() == DigToTheCenter.MINE) {
					client.setScreen(new JournalScreen());
				}
			}
			while (toggleHud.consumeClick()) {
				DepthHud.toggle();
			}
			while (surface.consumeClick()) {
				if (client.player != null && client.player.level().dimension() == DigToTheCenter.MINE) {
					ClientPlayNetworking.send(new Payloads.Action("surface", 0));
				}
			}
		});

		BlockRenderLayerMap.putBlock(ModContent.WHEEL, ChunkSectionLayer.CUTOUT);
		ClientPlayNetworking.registerGlobalReceiver(Payloads.OpenWheel.TYPE,
				(payload, context) -> context.client().setScreen(new WheelScreen()));
		ClientPlayNetworking.registerGlobalReceiver(Payloads.WheelResult.TYPE, (payload, context) -> {
			if (context.client().screen instanceof WheelScreen wheel) {
				wheel.spin(payload.sector(), payload.bet(), payload.win());
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Payloads.OpenShop.TYPE,
				(payload, context) -> context.client().setScreen(new ShopScreen()));
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Notice.TYPE, (payload, context) -> {
			if (context.client().screen instanceof ShopScreen shop) {
				shop.showNotice(payload.text());
			} else if (context.client().screen instanceof WheelScreen wheel) {
				wheel.showNotice(payload.text());
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Victory.TYPE, (payload, context) ->
				context.client().setScreen(new VictoryScreen(payload.earned(), payload.blocks(), payload.level())));

		ClientPlayNetworking.registerGlobalReceiver(Payloads.Toast.TYPE,
				(payload, context) -> Toasts.add(payload.title(), payload.text(), payload.color()));

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, DigToTheCenter.id("depth_hud"), DepthHud::render);
	}
}
