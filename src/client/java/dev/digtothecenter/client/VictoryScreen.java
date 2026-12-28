package dev.digtothecenter.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class VictoryScreen extends Screen {
	private final long earned;
	private final long blocks;
	private final int level;

	public VictoryScreen(long earned, long blocks, int level) {
		super(Component.translatable("victory.digtothecenter.title"));
		this.earned = earned;
		this.blocks = blocks;
		this.level = level;
	}

	@Override
	protected void init() {
		addRenderableWidget(Button.builder(Component.translatable("victory.digtothecenter.continue"), b -> onClose())
				.bounds(width / 2 - 75, height / 2 + 50, 150, 20).build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		int y = height / 2 - 50;
		graphics.drawCenteredString(font, title, width / 2, y, 0xFFFFD447);
		graphics.drawCenteredString(font, Component.translatable("victory.digtothecenter.earned", earned), width / 2, y + 24, 0xFF80FF80);
		graphics.drawCenteredString(font, Component.translatable("victory.digtothecenter.blocks", blocks), width / 2, y + 40, 0xFFFFFFFF);
		graphics.drawCenteredString(font, Component.translatable("victory.digtothecenter.level", level), width / 2, y + 56, 0xFFC78BFF);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
