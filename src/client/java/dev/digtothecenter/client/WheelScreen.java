package dev.digtothecenter.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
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
	private static final int W = 320;
	private static final int H = 232;
	private static final int SIZE = 144;
	private static final long DURATION = 4000;
	private static final int[] PERCENTS = {10, 25, 50, 100};
	private static final Deque<Integer> HISTORY = new ArrayDeque<>();

	private final List<UiButton> bets = new ArrayList<>();
	private final Confetti confetti = new Confetti();
	private boolean celebrate;
	private Component notice = Component.empty();
	private int noticeColor = Ui.WHITE;
	private float startAngle;
	private float targetAngle;
	private float angle;
	private long startTime = -1;
	private long tickTime;
	private long resultTime;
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
		celebrate = false;
		resultTime = 0;
		notice = Component.translatable("wheel.digtothecenter.spinning");
		noticeColor = Ui.WHITE;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		bets.clear();
		int i = 0;
		for (int percent : PERCENTS) {
			UiButton button = addRenderableWidget(new UiButton(left + 10 + 76 * i++, top + 206, 72, 19, Component.empty(),
					() -> ClientPlayNetworking.send(new Payloads.Action("wheel", percent))));
			button.centered = true;
			button.accent = 0xFFC78BFF;
			bets.add(button);
		}
		tick();
	}

	@Override
	public void tick() {
		if (startTime < 0 && minecraft.player != null) {
			shownBalance = minecraft.player.getAttachedOrElse(ModData.VIEW, HudView.EMPTY).balance();
		}
		for (int i = 0; i < bets.size(); i++) {
			long amount = shownBalance / 100 * PERCENTS[i] + shownBalance % 100 * PERCENTS[i] / 100;
			String label = PERCENTS[i] == 100 ? "MAX" : PERCENTS[i] + "%";
			bets.get(i).setMessage(Component.literal(label + " · " + Format.money(amount)));
			bets.get(i).active = startTime < 0;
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
			tickTime = Util.getMillis();
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.6F));
		}
		if (t < 1.0F) {
			return;
		}
		startTime = -1;
		resultTime = Util.getMillis();
		int multiplier = (int) (win / bet);
		HISTORY.addFirst(multiplier);
		if (HISTORY.size() > 7) {
			HISTORY.removeLast();
		}
		if (win > 0) {
			notice = Component.translatable("wheel.digtothecenter.win", multiplier, Format.money(win));
			noticeColor = Ui.GREEN;
			celebrate = true;
			confetti.restart();
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.0F));
		} else {
			notice = Component.translatable("wheel.digtothecenter.lose", Format.money(bet));
			noticeColor = 0xFFFF7070;
		}
	}

	private static int color(int multiplier) {
		return switch (multiplier) {
			case 0 -> 0xFF8A3A4E;
			case 2 -> 0xFF3CBE5A;
			case 5 -> 0xFF4682FF;
			default -> 0xFFFFD232;
		};
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.renderBackground(g, mouseX, mouseY, delta);
		animate();
		long now = Util.getMillis();
		Ui.panel(g, left, top, W, H, 0xFFC78BFF);
		g.drawString(font, title, left + 10, top + 8, Ui.GOLD, true);
		String money = Format.money(shownBalance) + " $";
		g.drawString(font, money, left + W - 10 - font.width(money), top + 8, Ui.GREEN, true);

		int cx = left + W / 2;
		int cy = top + 103;
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate((float) Math.toRadians(angle % 360));
		g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, -SIZE / 2, -SIZE / 2, 0.0F, 0.0F, SIZE, SIZE, SIZE, SIZE);
		// Подписи множителей вращаются вместе с колесом.
		float step = 360.0F / Economy.wheelSize();
		for (int i = 0; i < Economy.wheelSize(); i++) {
			int multiplier = Economy.wheelMultiplier(i);
			if (multiplier < 5) {
				continue;
			}
			g.pose().pushMatrix();
			g.pose().rotate((float) Math.toRadians((i + 0.5F) * step));
			g.drawCenteredString(font, "x" + multiplier, 0, -SIZE / 2 + 12, Ui.WHITE);
			g.pose().popMatrix();
		}
		g.pose().popMatrix();

		// Лампочки по ободу: бегут быстрее, пока колесо крутится.
		int phase = (int) (now / (startTime >= 0 ? 90 : 450));
		for (int i = 0; i < 24; i++) {
			double a = i * Math.PI / 12;
			int x = cx + (int) Math.round(Math.sin(a) * (SIZE / 2 + 5));
			int y = cy - (int) Math.round(Math.cos(a) * (SIZE / 2 + 5));
			boolean lit = (i + phase) % 3 == 0;
			g.fill(x - 2, y - 2, x + 2, y + 2, lit ? 0xFFFFF2B0 : 0xFF6A5A2A);
		}
		// Указатель дёргается на каждом секторе.
		int kick = now - tickTime < 60 ? 3 : 0;
		for (int i = 0; i < 12; i++) {
			int half = 8 - i * 2 / 3;
			g.fill(cx - half + kick * i / 11, cy - SIZE / 2 - 10 + i, cx + half + kick * i / 11, cy - SIZE / 2 - 9 + i,
					i < 2 ? Ui.WHITE : 0xFFFF3040);
		}

		// Слева — прошлые результаты, справа — шансы.
		g.drawString(font, Component.translatable("wheel.digtothecenter.history"), left + 10, top + 28, Ui.GRAY, false);
		int row = 0;
		for (int multiplier : HISTORY) {
			int y = top + 40 + 16 * row++;
			g.fill(left + 10, y, left + 40, y + 13, color(multiplier));
			g.drawCenteredString(font, "x" + multiplier, left + 25, y + 3, Ui.WHITE);
		}
		g.drawString(font, Component.translatable("wheel.digtothecenter.chances"), left + W - 62, top + 28, Ui.GRAY, false);
		int[][] odds = {{10, 2}, {5, 6}, {2, 22}, {0, 70}};
		for (int i = 0; i < odds.length; i++) {
			int y = top + 40 + 16 * i;
			g.fill(left + W - 62, y, left + W - 36, y + 13, color(odds[i][0]));
			g.drawCenteredString(font, "x" + odds[i][0], left + W - 49, y + 3, Ui.WHITE);
			g.drawString(font, odds[i][1] + "%", left + W - 32, y + 3, Ui.GRAY, false);
		}
		g.drawCenteredString(font, notice, cx, top + 190, noticeColor);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		if (celebrate) {
			confetti.render(g, width, height, false);
			long age = Util.getMillis() - resultTime;
			if (age < 2500 && bet > 0) {
				float scale = 3.0F + (float) Math.max(0, 1.0 - age / 250.0) * 3;
				g.pose().pushMatrix();
				g.pose().translate(width / 2.0F, top + 103);
				g.pose().scale(scale, scale);
				g.drawCenteredString(font, "x" + win / bet, 0, -4, Ui.GOLD);
				g.pose().popMatrix();
			}
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
