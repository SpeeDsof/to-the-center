package dev.digtothecenter.client;

import java.util.Locale;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Combo;
import dev.digtothecenter.core.Contract;
import dev.digtothecenter.core.Format;
import dev.digtothecenter.core.Layer;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.ToolTier;
import dev.digtothecenter.data.HudView;
import dev.digtothecenter.data.ModData;

/** Слева — шахтёр и деньги, справа — шкала глубины со слоями. */
final class DepthHud {
	private static final int W = 146;
	private static final int GAUGE = 128;
	private static boolean visible = true;
	private static long lastTotal = -1;
	private static long gain;
	private static long gainTime;
	private static Layer lastLayer;
	private static long bannerTime;

	private DepthHud() {
	}

	static void toggle() {
		visible = !visible;
	}

	static void render(GuiGraphics g, DeltaTracker tickCounter) {
		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client.player;
		if (!visible || player == null || client.screen != null || client.options.hideGui
				|| client.getDebugOverlay().showDebugScreen() || player.level().dimension() != DigToTheCenter.MINE) {
			return;
		}
		Font font = client.font;
		PlayerData data = ModData.get(player);
		HudView view = player.getAttachedOrElse(ModData.VIEW, HudView.EMPTY);

		Ui.panel(g, 4, 4, W, 92, Ui.GOLD);
		g.renderItem(new ItemStack(Items.GOLD_INGOT), 9, 8);
		g.drawString(font, Format.money(view.balance()) + " $", 30, 10, Ui.GREEN, true);
		String mult = String.format(Locale.ROOT, "x%.2f", data.multiplier());
		g.drawString(font, mult, W - 2 - font.width(mult), 10, 0xFFC78BFF, true);

		g.drawString(font, Component.translatable("hud.digtothecenter.level", data.level()), 10, 28, Ui.WHITE, true);
		Ui.bar(g, 10, 39, W - 12, 4, (double) data.xp() / PlayerData.xpToNextLevel(data.level()), Ui.GREEN);

		boolean full = data.bagCount() >= data.capacity();
		g.drawString(font, Component.translatable("hud.digtothecenter.bag", data.bagCount(), data.capacity()), 10, 49,
				full ? 0xFFFF5050 : Ui.WHITE, true);
		Ui.bar(g, 10, 60, W - 12, 5, (double) data.bagCount() / data.capacity(), full ? 0xFFFF5050 : 0xFF4FA8FF);

		ToolTier tool = ToolTier.byIndex(data.tool());
		g.renderItem(new ItemStack(ModContent.TOOLS.get(tool)), 9, 72);
		g.drawString(font, Component.translatable("item.digtothecenter." + tool.id()), 30, 76, 0xFF9FD8FF, true);

		heat(g, font, view);
		contracts(g, font, data, view.heat() > 0 ? 116 : 100);
		Toasts.render(g, font);
		bonuses(g, font, data, view);
		banner(g, font, Shaft.depthOf(player.getY()));
		gauge(g, font, data, view, Shaft.depthOf(player.getY()), g.guiWidth());
	}

	private static void heat(GuiGraphics g, Font font, HudView view) {
		if (view.heat() <= 0) {
			return;
		}
		boolean hot = view.heat() >= 80 && Util.getMillis() / 300 % 2 == 0;
		Ui.panel(g, 4, 99, W, 14, 0xFFFF7A30);
		g.drawString(font, Component.translatable("hud.digtothecenter.heat"), 9, 102, hot ? Ui.WHITE : 0xFFFF9A3C, true);
		Ui.bar(g, 46, 103, W - 48, 6, view.heat() / 100.0, view.heat() >= 80 ? 0xFFFF4020 : 0xFFFF9A3C);
	}

	/** Краткий список заданий под панелью. */
	private static void contracts(GuiGraphics g, Font font, PlayerData data, int top) {
		int y = top;
		for (Contract c : data.contracts()) {
			Component text = Component.translatable("contract.digtothecenter." + c.type().id(), Format.money(c.target()));
			g.drawString(font, text, 6, y, 0xFFE8E8F0, true);
			Ui.bar(g, 6, y + 10, W - 4, 2, (double) c.progress() / c.target(), 0xFF4FA8FF);
			y += 16;
		}
		g.drawString(font, Component.translatable("hud.digtothecenter.journal", data.skillPoints()), 6, y + 1,
				data.skillPoints() > 0 ? Ui.GOLD : Ui.GRAY, true);
	}

	/** Комбо, лихорадка и всплывающая ценность добычи. */
	private static void bonuses(GuiGraphics g, Font font, PlayerData data, HudView view) {
		long now = Util.getMillis();
		long total = data.bagValue() + data.earned();
		if (lastTotal >= 0 && total > lastTotal) {
			gain = now - gainTime < 600 ? gain + total - lastTotal : total - lastTotal;
			gainTime = now;
		}
		lastTotal = total;

		int cx = g.guiWidth() / 2;
		int cy = g.guiHeight() / 2;
		long age = now - gainTime;
		if (age < 900) {
			int alpha = (int) (255 * Math.min(1.0, (900 - age) / 400.0));
			if (alpha > 8) {
				g.drawString(font, "+" + Format.money(gain) + " $", cx + 14, cy - 6 - (int) (age / 60),
						alpha << 24 | 0x6BE675, true);
			}
		}
		if (view.combo() > 3) {
			Component text = Component.translatable("hud.digtothecenter.combo", view.combo(),
					String.format(Locale.ROOT, "%.2f", Combo.multiplier(view.combo())));
			g.drawCenteredString(font, text, cx, cy + 18, 0xFFFF9A3C);
		}
		if (view.rushSeconds() > 0) {
			Component text = Component.translatable("hud.digtothecenter.rush", view.rushSeconds());
			g.drawCenteredString(font, text, cx, 24, now / 300 % 2 == 0 ? Ui.GOLD : 0xFFFFFFFF);
		}
	}

	/** Крупная надпись при входе в новый слой. */
	private static void banner(GuiGraphics g, Font font, int depth) {
		Layer layer = depth == 0 ? null : Layer.atRow(depth - 1);
		if (layer != lastLayer) {
			lastLayer = layer;
			bannerTime = Util.getMillis();
		}
		long age = Util.getMillis() - bannerTime;
		if (layer == null || age > 2500) {
			return;
		}
		int alpha = (int) (255 * Math.min(1.0, Math.min(age / 250.0, (2500 - age) / 600.0)));
		if (alpha <= 8) {
			return;
		}
		int color = alpha << 24 | layer.color() & 0x00FFFFFF;
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2.0F, g.guiHeight() / 4.0F);
		g.pose().scale(2.0F, 2.0F);
		Component name = Component.translatable(layer.translationKey());
		g.drawCenteredString(font, name, 0, 0, color);
		int half = font.width(name) / 2 + 8;
		g.fill(-half, 11, half, 12, color);
		g.pose().popMatrix();
	}

	private static void gauge(GuiGraphics g, Font font, PlayerData data, HudView view, int depth, int screenWidth) {
		int x = screenWidth - 20;
		int y = 22;
		Ui.panel(g, x - 6, 4, 22, GAUGE + 26, Ui.GOLD);
		String percent = Shaft.percent(view.teamDepth()) + "%";
		g.drawCenteredString(font, percent, x + 5, 9, Ui.GOLD);
		for (Layer layer : Layer.values()) {
			int from = y + GAUGE * layer.ordinal() * Shaft.LAYER_HEIGHT / Shaft.CHAMBER_ROW;
			int to = y + GAUGE * (layer.ordinal() + 1) * Shaft.LAYER_HEIGHT / Shaft.CHAMBER_ROW;
			boolean locked = layer.requiredTier() > data.tool();
			g.fill(x, from, x + 10, to, locked ? (layer.color() & 0x00FFFFFF) | 0x50000000 : layer.color());
		}
		g.fill(x, y + GAUGE * Shaft.MINE_ROWS / Shaft.CHAMBER_ROW, x + 10, y + GAUGE, 0xFF802020);
		int marker = y + GAUGE * Math.min(depth, Shaft.CHAMBER_ROW) / Shaft.CHAMBER_ROW;
		g.fill(x - 4, marker - 1, x + 14, marker + 1, Ui.WHITE);

		Component name = depth == 0 ? Component.translatable("hud.digtothecenter.surface")
				: Component.translatable(Layer.atRow(depth - 1).translationKey());
		Component meters = Component.translatable("hud.digtothecenter.depth", depth);
		int color = depth == 0 ? Ui.WHITE : Layer.atRow(depth - 1).color();
		g.drawString(font, name, x - 10 - font.width(name), 8, color, true);
		g.drawString(font, meters, x - 10 - font.width(meters), 20, Ui.WHITE, true);
	}
}
