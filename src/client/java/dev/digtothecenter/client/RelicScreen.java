package dev.digtothecenter.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Relic;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.net.Payloads;

/** Выбор реликвии: три большие карточки. */
public class RelicScreen extends Screen {
	private static final int CARD_W = 118;
	private static final int CARD_H = 150;
	private PlayerData shown = PlayerData.NEW;
	private long opened = Util.getMillis();

	public RelicScreen() {
		super(Component.translatable("relic.digtothecenter.title"));
	}

	@Override
	protected void init() {
		if (minecraft.player == null) {
			return;
		}
		shown = ModData.get(minecraft.player);
		int count = shown.offer().size();
		int left = width / 2 - (count * (CARD_W + 8) - 8) / 2;
		for (int i = 0; i < count; i++) {
			addRenderableWidget(new CardWidget(left + i * (CARD_W + 8), height / 2 - CARD_H / 2 + 10, i,
					Relic.values()[shown.offer().get(i)]));
		}
	}

	@Override
	public void tick() {
		if (minecraft.player == null) {
			return;
		}
		PlayerData now = ModData.get(minecraft.player);
		if (now.picks() != shown.picks() || !now.offer().equals(shown.offer())) {
			if (now.picks() <= 0) {
				onClose();
			} else {
				opened = Util.getMillis();
				rebuildWidgets();
			}
		}
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.renderBackground(g, mouseX, mouseY, delta);
		g.drawCenteredString(font, title, width / 2, height / 2 - CARD_H / 2 - 16, Ui.GOLD);
		g.drawCenteredString(font, Component.translatable("relic.digtothecenter.hint"), width / 2,
				height / 2 + CARD_H / 2 + 18, Ui.GRAY);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private final class CardWidget extends AbstractWidget {
		private final int index;
		private final Relic relic;

		CardWidget(int x, int y, int index, Relic relic) {
			super(x, y, CARD_W, CARD_H, Component.translatable("relic.digtothecenter." + relic.id()));
			this.index = index;
			this.relic = relic;
		}

		@Override
		public void onClick(MouseButtonEvent event, boolean doubleClick) {
			// Защита от случайного клика сразу после открытия.
			if (Util.getMillis() - opened > 600) {
				ClientPlayNetworking.send(new Payloads.Action("pick", index));
				opened = Util.getMillis();
			}
		}

		@Override
		protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
			int x = getX();
			int y = getY() - (isHovered() ? 4 : 0);
			Ui.panel(g, x, y, width, height, isHovered() ? Ui.GOLD : 0xFFC78BFF);
			g.pose().pushMatrix();
			g.pose().translate(x + width / 2 - 24, y + 14);
			g.pose().scale(3.0F, 3.0F);
			g.renderItem(Icons.relic(relic), 0, 0);
			g.pose().popMatrix();
			int line = y + 70;
			for (var text : font.split(getMessage(), width - 12)) {
				g.drawCenteredString(font, text, x + width / 2, line, Ui.GOLD);
				line += 10;
			}
			line += 6;
			for (var text : font.split(Component.translatable("relic.digtothecenter." + relic.id() + ".desc"), width - 12)) {
				g.drawCenteredString(font, text, x + width / 2, line, Ui.WHITE);
				line += 10;
			}
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			defaultButtonNarrationText(output);
		}
	}
}
