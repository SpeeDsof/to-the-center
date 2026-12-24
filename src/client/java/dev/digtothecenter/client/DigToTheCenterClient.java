package dev.digtothecenter.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import dev.digtothecenter.DigToTheCenter;

public class DigToTheCenterClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(
				Identifier.fromNamespaceAndPath(DigToTheCenter.MOD_ID, "main"));
		KeyMapping toggleHud = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.digtothecenter.toggle_hud", InputConstants.Type.KEYSYM, InputConstants.KEY_H, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleHud.consumeClick()) {
				DepthHud.toggle();
			}
		});

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath(DigToTheCenter.MOD_ID, "depth_hud"), DepthHud::render);
	}
}
