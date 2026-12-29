package dev.digtothecenter.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Format;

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
		addRenderableWidget(new UiButton(width / 2 - 75, height / 2 + 52, 150, 22,
				Component.translatable("victory.digtothecenter.continue"), this::onClose)).centered = true;
	}

	private final Confetti confetti = new Confetti();

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		confetti.render(g, width, height, true);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.renderBackground(g, mouseX, mouseY, delta);
		int y = height / 2 - 80;
		Ui.panel(g, width / 2 - 140, y, 280, 164, Ui.GOLD);
		g.renderItem(new ItemStack(ModContent.CORE), width / 2 - 8, y + 12);
		g.drawCenteredString(font, title, width / 2, y + 36, Ui.GOLD);
		g.drawCenteredString(font, Component.translatable("victory.digtothecenter.earned", Format.money(earned)), width / 2, y + 62, Ui.GREEN);
		g.drawCenteredString(font, Component.translatable("victory.digtothecenter.blocks", blocks), width / 2, y + 78, Ui.WHITE);
		g.drawCenteredString(font, Component.translatable("victory.digtothecenter.level", level), width / 2, y + 94, 0xFFC78BFF);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
