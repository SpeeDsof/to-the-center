package dev.digtothecenter.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Кнопка-карточка: значок, заголовок, подпись и текст справа. */
class UiButton extends AbstractWidget {
	ItemStack item = ItemStack.EMPTY;
	/** Имя значка из textures/gui/icon или пусто. */
	String icon = "";
	Component subtitle = Component.empty();
	Component right = Component.empty();
	int accent = Ui.GOLD;
	int rightColor = Ui.WHITE;
	int subtitleColor = Ui.GRAY;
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
		Ui.box(g, hover ? "button_hover" : active ? "button" : "button_off", x, y, width, height);
		if (hover) {
			Ui.frame(g, x, y, width, height, accent);
		}
		int color = active ? Ui.WHITE : Ui.GRAY;
		if (centered) {
			g.drawCenteredString(font, getMessage(), x + width / 2, y + (height - 8) / 2, color);
			return;
		}
		int textX = x + 7;
		int size = Math.min(22, height - 4);
		if (!icon.isEmpty()) {
			Ui.icon(g, icon, x + 4, y + (height - size) / 2, size);
			textX = x + 8 + size;
		} else if (!item.isEmpty()) {
			g.renderItem(item, x + 5, y + (height - 16) / 2);
			textX = x + 26;
		}
		boolean twoLines = height >= 22;
		g.drawString(font, getMessage(), textX, twoLines ? y + (height - 19) / 2 : y + (height - 8) / 2, color, true);
		if (twoLines) {
			g.drawString(font, subtitle, textX, y + (height - 19) / 2 + 11, subtitleColor, false);
		}
		g.drawString(font, right, x + width - 7 - font.width(right), y + (height - 8) / 2, rightColor, true);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
