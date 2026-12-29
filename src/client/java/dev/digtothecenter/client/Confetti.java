package dev.digtothecenter.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Util;

/** Конфетти поверх окна: положение считается от времени, состояния не хранит. */
final class Confetti {
	private static final int[] COLORS = {0xFFFFD447, 0xFF6BE675, 0xFF4FA8FF, 0xFFC78BFF, 0xFFFF6B6B};
	private long start = Util.getMillis();

	void restart() {
		start = Util.getMillis();
	}

	void render(GuiGraphics g, int width, int height, boolean loop) {
		long age = Util.getMillis() - start;
		if (!loop && age > 3000) {
			return;
		}
		for (int i = 0; i < 90; i++) {
			double seconds = age / 1000.0 + (loop ? i * 0.13 : -(i % 10) * 0.05);
			if (seconds < 0) {
				continue;
			}
			double speed = 60 + i * 37 % 70;
			int y = (int) (seconds * speed % (height + 20)) - 10;
			int x = (int) Math.floorMod((long) (i * 97 + Math.sin(seconds * 3 + i) * 18), width);
			int w = 2 + (int) Math.abs(Math.sin(seconds * 6 + i) * 3);
			g.fill(x, y, x + w, y + 3, COLORS[i % COLORS.length]);
		}
	}
}
