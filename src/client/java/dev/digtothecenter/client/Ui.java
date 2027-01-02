package dev.digtothecenter.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import dev.digtothecenter.DigToTheCenter;

/** Общий стиль: скруглённые окна из текстур, значки и полоски. */
final class Ui {
	static final int GOLD = 0xFFFFD447;
	static final int GREEN = 0xFF6BE675;
	static final int GRAY = 0xFF9AA0B5;
	static final int WHITE = 0xFFFFFFFF;
	static final int RED = 0xFFFF7070;
	static final int PURPLE = 0xFFC78BFF;

	private static final Identifier PANEL = tex("panel");
	private static final Identifier BORDER = tex("border");
	private static final Identifier PILL = tex("pill");
	private static final Identifier GLOW = tex("glow");

	private Ui() {
	}

	static Identifier tex(String name) {
		return DigToTheCenter.id("textures/gui/" + name + ".png");
	}

	/** Окно из девяти частей: углы не растягиваются. size — сторона текстуры, src — угол в ней, corner — на экране. */
	private static void nine(GuiGraphics g, Identifier id, int x, int y, int w, int h, int size, int src, int corner, int color) {
		int c = Math.max(1, Math.min(corner, Math.min(w, h) / 2));
		int[] xs = {x, x + c, x + w - c, x + w};
		int[] ys = {y, y + c, y + h - c, y + h};
		int[] us = {0, src, size - src, size};
		for (int i = 0; i < 3; i++) {
			for (int j = 0; j < 3; j++) {
				int dw = xs[i + 1] - xs[i];
				int dh = ys[j + 1] - ys[j];
				if (dw > 0 && dh > 0) {
					g.blit(RenderPipelines.GUI_TEXTURED, id, xs[i], ys[j], us[i], us[j], dw, dh,
							us[i + 1] - us[i], us[j + 1] - us[j], size, size, color);
				}
			}
		}
	}

	static void box(GuiGraphics g, String name, int x, int y, int w, int h) {
		nine(g, tex(name), x, y, w, h, 64, 16, 7, WHITE);
	}

	static void frame(GuiGraphics g, int x, int y, int w, int h, int color) {
		nine(g, BORDER, x, y, w, h, 64, 16, 7, color);
	}

	static void panel(GuiGraphics g, int x, int y, int w, int h, int accent) {
		nine(g, PILL, x + 2, y + 3, w, h, 32, 16, 8, 0x50000000);
		nine(g, PANEL, x, y, w, h, 64, 16, 8, WHITE);
		nine(g, BORDER, x, y, w, h, 64, 16, 8, accent & 0x00FFFFFF | 0xD0000000);
	}

	static void pill(GuiGraphics g, int x, int y, int w, int h, int color) {
		nine(g, PILL, x, y, w, h, 32, 16, h / 2, color);
	}

	static void bar(GuiGraphics g, int x, int y, int w, int h, double fraction, int color) {
		pill(g, x, y, w, h, 0xFF0B0C14);
		int filled = (int) (w * Math.clamp(fraction, 0.0, 1.0));
		if (filled > 0) {
			pill(g, x, y, Math.max(h, filled), h, color);
		}
	}

	/** Значок из textures/gui/icon. */
	static void icon(GuiGraphics g, String name, int x, int y, int size) {
		icon(g, name, x, y, size, WHITE);
	}

	static void icon(GuiGraphics g, String name, int x, int y, int size, int color) {
		g.blit(RenderPipelines.GUI_TEXTURED, tex("icon/" + name), x, y, 0.0F, 0.0F, size, size, 64, 64, 64, 64, color);
	}

	static void glow(GuiGraphics g, int cx, int cy, int radius, int color) {
		g.blit(RenderPipelines.GUI_TEXTURED, GLOW, cx - radius, cy - radius, 0.0F, 0.0F, radius * 2, radius * 2, 64, 64, 64, 64, color);
	}

	/** Стрелка, повёрнутая на angle градусов: 0 — вверх. */
	static void arrow(GuiGraphics g, int x, int y, float angle, int size, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().rotate((float) Math.toRadians(angle));
		icon(g, "arrow", -size / 2, -size / 2, size, color);
		g.pose().popMatrix();
	}
}
