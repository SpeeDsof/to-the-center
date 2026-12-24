package dev.digtothecenter.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

import dev.digtothecenter.core.Depth;
import dev.digtothecenter.core.Layer;
import dev.digtothecenter.core.PlayerProgress;
import dev.digtothecenter.data.ModAttachments;

final class DepthHud {
	private static final int WIDTH = 150;
	private static boolean visible = true;

	private DepthHud() {
	}

	static void toggle() {
		visible = !visible;
	}

	static void render(GuiGraphics graphics, DeltaTracker tickCounter) {
		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client.player;
		if (!visible || player == null || client.options.hideGui || client.getDebugOverlay().showDebugScreen()
				|| player.level().dimension() != Level.OVERWORLD) {
			return;
		}

		Font font = client.font;
		PlayerProgress progress = ModAttachments.get(player);
		int depth = Depth.fromY(player.getY());
		Layer layer = Layer.atDepth(depth);

		graphics.fill(4, 4, 8 + WIDTH, 70, 0xA0101018);
		graphics.fill(4, 4, 6, 70, layer.color());
		graphics.drawString(font, Component.translatable(layer.translationKey()), 10, 8, layer.color(), true);
		graphics.drawString(font, Component.translatable("hud.digtothecenter.depth", depth), 10, 20, 0xFFFFFFFF, true);
		graphics.drawString(font, Component.translatable("hud.digtothecenter.temperature", layer.temperature()), 10, 32, 0xFFFFB060, true);
		graphics.drawString(font, Component.translatable("hud.digtothecenter.level", progress.level()), 10, 44, 0xFF80FF80, true);

		boolean maxed = progress.level() >= PlayerProgress.MAX_LEVEL;
		long needed = PlayerProgress.xpToNextLevel(progress.level());
		int filled = maxed ? WIDTH - 8 : (int) ((WIDTH - 8) * Math.min(progress.xp(), needed) / needed);
		graphics.fill(10, 58, 10 + WIDTH - 8, 64, 0xFF303040);
		graphics.fill(10, 58, 10 + filled, 64, 0xFF50D050);
	}
}
