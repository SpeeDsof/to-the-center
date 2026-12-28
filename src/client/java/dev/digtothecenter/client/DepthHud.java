package dev.digtothecenter.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.core.Layer;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.ToolTier;
import dev.digtothecenter.core.Upgrade;
import dev.digtothecenter.data.HudView;
import dev.digtothecenter.data.ModData;

final class DepthHud {
	private static final int WIDTH = 170;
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
				|| player.level().dimension() != DigToTheCenter.MINE) {
			return;
		}

		Font font = client.font;
		PlayerData data = ModData.get(player);
		HudView view = player.getAttachedOrElse(ModData.VIEW, HudView.EMPTY);
		int depth = Shaft.depthOf(player.getY());
		Layer layer = Layer.atRow(depth);
		Component layerName = depth == 0 ? Component.translatable("hud.digtothecenter.surface")
				: Component.translatable(layer.translationKey());

		graphics.fill(4, 4, 8 + WIDTH, 104, 0xA0101018);
		graphics.fill(4, 4, 6, 104, layer.color());
		int y = 8;
		y = line(graphics, font, layerName, y, layer.color());
		y = line(graphics, font, Component.translatable("hud.digtothecenter.depth", depth), y, 0xFFFFFFFF);
		y = line(graphics, font, Component.translatable("hud.digtothecenter.progress", Shaft.percent(view.teamDepth())), y, 0xFFFFD447);
		y = line(graphics, font, Component.translatable("hud.digtothecenter.money", view.balance()), y, 0xFF80FF80);
		y = line(graphics, font, Component.translatable("hud.digtothecenter.tool",
				Component.translatable("item.digtothecenter." + ToolTier.byIndex(data.tool()).id()),
				data.upgrade(Upgrade.POWER)), y, 0xFF9FD8FF);
		y = line(graphics, font, Component.translatable("hud.digtothecenter.multiplier",
				String.format("%.2f", data.multiplier()), data.level()), y, 0xFFC78BFF);
		line(graphics, font, Component.translatable("hud.digtothecenter.bag", data.bagCount(), data.capacity()), y,
				data.bagCount() >= data.capacity() ? 0xFFFF5050 : 0xFFFFFFFF);

		// Полоска общего прогресса проходки.
		graphics.fill(10, 93, WIDTH + 2, 99, 0xFF303040);
		graphics.fill(10, 93, 10 + (WIDTH - 8) * Shaft.percent(view.teamDepth()) / 100, 99, 0xFFFFB020);
	}

	private static int line(GuiGraphics graphics, Font font, Component text, int y, int color) {
		graphics.drawString(font, text, 10, y, color, true);
		return y + 12;
	}
}
