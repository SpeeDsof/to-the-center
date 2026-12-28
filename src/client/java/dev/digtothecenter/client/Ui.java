package dev.digtothecenter.client;

import net.minecraft.client.gui.GuiGraphics;

/** Общий стиль окон и панелей. */
final class Ui {
	static final int GOLD = 0xFFFFD447;
	static final int GREEN = 0xFF6BE675;
	static final int GRAY = 0xFF9AA0B5;
	static final int WHITE = 0xFFFFFFFF;

	private Ui() {
	}

	static void frame(GuiGraphics g, int x, int y, int w, int h, int accent) {
		g.fill(x, y, x + w, y + 1, accent);
		g.fill(x, y + h - 1, x + w, y + h, accent);
		g.fill(x, y + 1, x + 1, y + h - 1, accent);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, accent);
	}

	static void panel(GuiGraphics g, int x, int y, int w, int h, int accent) {
		g.fill(x + 3, y + 3, x + w + 3, y + h + 3, 0x60000000);
		g.fillGradient(x, y, x + w, y + h, 0xF0232742, 0xF010111E);
		frame(g, x, y, w, h, accent);
		frame(g, x + 2, y + 2, w - 4, h - 4, 0x30FFFFFF);
	}

	static void bar(GuiGraphics g, int x, int y, int w, int h, double fraction, int color) {
		g.fill(x, y, x + w, y + h, 0xFF0B0C14);
		int filled = (int) (w * Math.clamp(fraction, 0.0, 1.0));
		if (filled > 0) {
			g.fill(x, y, x + filled, y + h, color);
			g.fill(x, y, x + filled, y + 1, 0x60FFFFFF);
		}
	}
}
