package dev.digtothecenter.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** Карточки-уведомления в правом нижнем углу. */
final class Toasts {
	private static final long LIFE = 4500;

	private record Entry(Component title, Component text, int color, long born) {
	}

	private static final List<Entry> LIST = new ArrayList<>();

	private Toasts() {
	}

	static void add(Component title, Component text, int color) {
		LIST.add(new Entry(title, text, color, Util.getMillis()));
		while (LIST.size() > 4) {
			LIST.removeFirst();
		}
	}

	static void render(GuiGraphics g, Font font) {
		long now = Util.getMillis();
		LIST.removeIf(e -> now - e.born > LIFE);
		for (int i = 0; i < LIST.size(); i++) {
			Entry e = LIST.get(LIST.size() - 1 - i);
			long age = now - e.born;
			// Выезжает справа и уезжает обратно.
			double shown = Math.min(1.0, Math.min(age / 250.0, (LIFE - age) / 250.0));
			int w = Math.max(130, Math.max(font.width(e.title), font.width(e.text)) + 18);
			int x = g.guiWidth() - (int) ((w + 6) * shown);
			int y = g.guiHeight() - 70 - i * 32;
			Ui.panel(g, x, y, w, 28, e.color);
			g.fill(x + 3, y + 3, x + 6, y + 25, e.color);
			g.drawString(font, e.title, x + 11, y + 5, e.color, true);
			g.drawString(font, e.text, x + 11, y + 16, Ui.WHITE, false);
		}
	}
}
