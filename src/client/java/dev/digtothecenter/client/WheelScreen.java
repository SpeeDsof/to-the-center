package dev.digtothecenter.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.core.Economy;
import dev.digtothecenter.core.Format;
import dev.digtothecenter.data.HudView;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.net.Payloads;

public class WheelScreen extends Screen {
	private static final Identifier TEXTURE = DigToTheCenter.id("textures/block/fortune_wheel.png");
	private static final int W = 300;
	private static final int H = 232;
	private static final int SIZE = 140;
	private static final long DURATION = 4000;

	private final List<UiButton> bets = new ArrayList<>();
	private Component notice = Component.empty();
	private int noticeColor = Ui.WHITE;
	private float startAngle;
	private float targetAngle;
	private float angle;
	private long startTime = -1;
	private long shownBalance;
	private long win;
	private long bet;
	private int lastSector;
	private int left;
	private int top;

	public WheelScreen() {
		super(Component.translatable("wheel.digtothecenter.title"));
	}

	void showNotice(Component text) {
		notice = text;
		noticeColor = 0xFFFF7070;
	}

	/** Сервер уже решил исход; здесь только анимация до нужного сектора. */
	void spin(int sector, long newBet, long newWin) {
		bet = newBet;
		win = newWin;
		float step = 360.0F / Economy.wheelSize();
		float wanted = 360 - (sector + 0.5F) * step;
		startAngle = angle;
		targetAngle = angle + 360 * 5 + ((wanted - angle % 360) + 360) % 360;
		startTime = Util.getMillis();
		notice = Component.translatable("wheel.digtothecenter.spinning");
		noticeColor = Ui.WHITE;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		bets.clear();
		int i = 0;
		for (int percent : new int[] {10, 25, 50, 100}) {
			UiButton button = addRenderableWidget(new UiButton(left + 10 + 71 * i++, top + 206, 67, 19,
					percent == 100 ? Component.translatable("wheel.digtothecenter.all_in")
							: Component.translatable("shop.digtothecenter.bet", percent),
					() -> ClientPlayNetworking.send(new Payloads.Action("wheel", percent))));
			button.centered = true;
			bets.add(button);
		}
	}

	@Override
	public void tick() {
		bets.forEach(b -> b.active = startTime < 0);
		if (startTime < 0 && minecraft.player != null) {
			shownBalance = minecraft.player.getAttachedOrElse(ModData.VIEW, HudView.EMPTY).balance();
		}
	}

	private void animate() {
		if (startTime < 0) {
			return;
		}
		float t = Math.min(1.0F, (Util.getMillis() - startTime) / (float) DURATION);
		float eased = 1 - (1 - t) * (1 - t) * (1 - t);
		angle = startAngle + (targetAngle - startAngle) * eased;
		int sector = (int) (angle / (360.0F / Economy.wheelSize()));
		if (sector != lastSector) {
			lastSector = sector;
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.6F));
		}
		if (t >= 1.0F) {
			startTime = -1;
			if (win > 0) {
				notice = Component.translatable("wheel.digtothecenter.win", win / bet, Format.money(win));
				noticeColor = Ui.GREEN;
				minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.0F));
			} else {
				notice = Component.translatable("wheel.digtothecenter.lose", Format.money(bet));
				noticeColor = 0xFFFF7070;
			}
		}
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.renderBackground(g, mouseX, mouseY, delta);
		animate();
		Ui.panel(g, left, top, W, H, 0xFFC78BFF);
		g.drawString(font, title, left + 10, top + 8, Ui.GOLD, true);
		String money = Format.money(shownBalance) + " $";
		g.drawString(font, money, left + W - 10 - font.width(money), top + 8, Ui.GREEN, true);

		int cx = left + W / 2;
		int cy = top + 98;
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate((float) Math.toRadians(angle % 360));
		g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, -SIZE / 2, -SIZE / 2, 0.0F, 0.0F, SIZE, SIZE, SIZE, SIZE);
		g.pose().popMatrix();
		// Указатель сверху.
		for (int i = 0; i < 10; i++) {
			g.fill(cx - 9 + i, cy - SIZE / 2 - 8 + i, cx + 9 - i, cy - SIZE / 2 - 7 + i, i < 2 ? Ui.WHITE : 0xFFFF3040);
		}
		g.drawCenteredString(font, Component.translatable("shop.digtothecenter.odds"), cx, top + 176, Ui.GRAY);
		g.drawCenteredString(font, notice, cx, top + 190, noticeColor);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
