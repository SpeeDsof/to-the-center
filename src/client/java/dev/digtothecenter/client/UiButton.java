package dev.digtothecenter.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Кнопка-карточка: значок, заголовок, подпись, текст справа и полоска уровня. */
class UiButton extends AbstractWidget {
	ItemStack icon = ItemStack.EMPTY;
	Component subtitle = Component.empty();
	Component right = Component.empty();
	/** Третья строка для высоких карточек. */
	Component detail = Component.empty();
	int accent = Ui.GOLD;
	int rightColor = Ui.WHITE;
	double progress = -1;
	boolean centered;
	private final Runnable action;

	UiButton(int x, int y, int w, int h, Component title, Runnable action) {
		super(x, y, w, h, title);
		this.action = action;
	}

	@Override
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
		action.run();
	}

	@Override
	protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
		Font font = Minecraft.getInstance().font;
		int x = getX();
		int y = getY();
		boolean hover = active && isHovered();
		g.fillGradient(x, y, x + width, y + height, hover ? 0xFF454C7A : 0xFF2C3050, hover ? 0xFF2F3458 : 0xFF1C1F36);
		Ui.frame(g, x, y, width, height, hover ? accent : active ? 0xFF5A6090 : 0xFF33364F);
		int color = active ? Ui.WHITE : Ui.GRAY;
		if (centered) {
			g.drawCenteredString(font, getMessage(), x + width / 2, y + (height - 8) / 2, color);
			return;
		}
		int textX = x + 6;
		if (!icon.isEmpty()) {
			g.renderItem(icon, x + 4, y + (height - 16) / 2);
			textX = x + 24;
		}
		boolean twoLines = height >= 24;
		g.drawString(font, getMessage(), textX, twoLines ? y + 4 : y + (height - 8) / 2, color, true);
		if (twoLines) {
			g.drawString(font, subtitle, textX, y + 15, Ui.GRAY, false);
			if (height >= 40) {
				g.drawString(font, detail, textX, y + 28, 0xFFD8B8FF, false);
			}
		} else {
			g.drawString(font, subtitle, x + 130, y + (height - 8) / 2, Ui.GRAY, false);
		}
		g.drawString(font, right, x + width - 6 - font.width(right), y + (height - 8) / 2, rightColor, true);
		if (progress >= 0) {
			Ui.bar(g, x + 1, y + height - 3, width - 2, 2, progress, accent);
		}
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
