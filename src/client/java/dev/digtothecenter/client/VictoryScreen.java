package dev.digtothecenter.client;

import java.util.Locale;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Format;

public class VictoryScreen extends Screen {
	private final long earned;
	private final long blocks;
	private final int seconds;
	private final int relics;
	private final Confetti confetti = new Confetti();

	public VictoryScreen(long earned, long blocks, int seconds, int relics) {
		super(Component.translatable("victory.digtothecenter.title"));
		this.earned = earned;
		this.blocks = blocks;
		this.seconds = seconds;
		this.relics = relics;
	}

	@Override
	protected void init() {
		addRenderableWidget(new UiButton(width / 2 - 75, height / 2 + 60, 150, 22,
				Component.translatable("victory.digtothecenter.continue"), this::onClose)).centered = true;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		confetti.render(g, width, height, true);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.renderBackground(g, mouseX, mouseY, delta);
		int y = height / 2 - 90;
		Ui.panel(g, width / 2 - 140, y, 280, 182, Ui.GOLD);
		g.renderItem(new ItemStack(ModContent.CORE), width / 2 - 8, y + 12);
		g.drawCenteredString(font, title, width / 2, y + 36, Ui.GOLD);
		String time = String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
		g.drawCenteredString(font, Component.translatable("victory.digtothecenter.time", time), width / 2, y + 60, Ui.WHITE);
		g.drawCenteredString(font, Component.translatable("victory.digtothecenter.earned", Format.money(earned)), width / 2, y + 76, Ui.GREEN);
		g.drawCenteredString(font, Component.translatable("victory.digtothecenter.blocks", blocks), width / 2, y + 92, Ui.WHITE);
		g.drawCenteredString(font, Component.translatable("victory.digtothecenter.relics", relics), width / 2, y + 108, 0xFFC78BFF);
		g.drawCenteredString(font, Component.translatable("victory.digtothecenter.thanks"), width / 2, y + 128, Ui.GRAY);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
