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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import dev.digtothecenter.core.Format;
import dev.digtothecenter.core.Wheel;
import dev.digtothecenter.data.HudView;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.net.Payloads;

public class WheelScreen extends Screen {
	private static final int W = 390;
	private static final int H = 238;
	private static final int SIZE = 156;
	private static final long DURATION = 4600;
	private static final long FLIP = 900;
	private static final int[] PERCENTS = {10, 25, 50, 100};
	private static final Deque<Wheel.Prize> HISTORY = new ArrayDeque<>();

	private final List<UiButton> bets = new ArrayList<>();
	private final Confetti confetti = new Confetti();
	private UiButton gamble;
	private boolean celebrate;
	private Component notice = Component.empty();
	private int noticeColor = Ui.WHITE;
	private String stamp = "";
	private Wheel.Prize prize;
	private float startAngle;
	private float targetAngle;
	private float angle;
	private long startTime = -1;
	private long tickTime;
	private long resultTime;
	private long shownBalance;
	private long jackpot;
	private long win;
	private long bet;
	private int extra;
	private int lastSector;
	/** Выигрыш, которым можно рискнуть. */
	private long stake;
	private long flipTime = -1;
	private boolean flipWon;
	private long flipAmount;
	private boolean flipAgain;
	private int left;
	private int top;

	public WheelScreen() {
		super(Component.translatable("wheel.digtothecenter.title"));
	}

	void showNotice(Component text) {
		notice = text;
		noticeColor = Ui.RED;
	}

	/** Сервер уже решил исход; здесь только анимация до нужного сектора. */
	void spin(int sector, long newBet, long newWin, int newPrize, int newExtra) {
		bet = newBet;
		win = newWin;
		prize = Wheel.Prize.values()[newPrize];
		extra = newExtra;
		stake = 0;
		float step = 360.0F / Wheel.size();
		float wanted = 360 - (sector + 0.5F) * step;
		startAngle = angle;
		targetAngle = angle + 360 * 6 + ((wanted - angle % 360) + 360) % 360;
		startTime = Util.getMillis();
		celebrate = false;
		stamp = "";
		notice = Component.translatable("wheel.digtothecenter.spinning");
		noticeColor = Ui.WHITE;
	}

	void gambled(boolean won, long amount, boolean again) {
		flipTime = Util.getMillis();
		flipWon = won;
		flipAmount = amount;
		flipAgain = again;
		celebrate = false;
		stamp = "";
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		bets.clear();
		int i = 0;
		for (int percent : PERCENTS) {
			UiButton button = addRenderableWidget(new UiButton(left + 20 + 88 * i++, top + 214, 86, 19, Component.empty(),
					() -> ClientPlayNetworking.send(new Payloads.Action("wheel", percent))));
			button.centered = true;
			button.accent = Ui.PURPLE;
			bets.add(button);
		}
		gamble = addRenderableWidget(new UiButton(left + W / 2 - 96, top + 192, 192, 19, Component.empty(), () -> {
			ClientPlayNetworking.send(new Payloads.Action("gamble", 0));
			stake = 0;
		}));
		gamble.centered = true;
		gamble.accent = Ui.GOLD;
		tick();
	}

	private boolean busy() {
		return startTime >= 0 || flipTime >= 0;
	}

	@Override
	public void tick() {
		if (!busy() && minecraft.player != null) {
			HudView view = minecraft.player.getAttachedOrElse(ModData.VIEW, HudView.EMPTY);
			shownBalance = view.balance();
			jackpot = view.jackpot();
		}
		for (int i = 0; i < bets.size(); i++) {
			long amount = shownBalance / 100 * PERCENTS[i] + shownBalance % 100 * PERCENTS[i] / 100;
			String label = PERCENTS[i] == 100 ? "MAX" : PERCENTS[i] + "%";
			bets.get(i).setMessage(Component.literal(label + " · " + Format.money(amount)));
			bets.get(i).active = !busy() && amount >= Wheel.MIN_BET;
		}
		gamble.visible = !busy() && stake > 0 && shownBalance >= stake;
		gamble.setMessage(Component.translatable("wheel.digtothecenter.double", Format.money(stake)));
	}

	private void animate() {
		long now = Util.getMillis();
		if (flipTime >= 0 && now - flipTime >= FLIP) {
			flipTime = -1;
			if (flipWon) {
				notice = Component.translatable("wheel.digtothecenter.doubled", Format.money(flipAmount));
				noticeColor = Ui.GREEN;
				stake = flipAgain ? flipAmount : 0;
				celebrate(flipAmount > 0 ? "x2" : "");
			} else {
				notice = Component.translatable("wheel.digtothecenter.lost_double");
				noticeColor = Ui.RED;
				minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 0.8F));
			}
		}
		if (startTime < 0) {
			return;
		}
		float t = Math.min(1.0F, (now - startTime) / (float) DURATION);
		// Долгое замедление в конце: стрелка еле переваливает через секторы.
		float eased = 1 - (float) Math.pow(1 - t, 4);
		angle = startAngle + (targetAngle - startAngle) * eased;
		int sector = (int) (angle / (360.0F / Wheel.size()));
		if (sector != lastSector) {
			lastSector = sector;
			tickTime = now;
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.2F + t * 0.8F));
		}
		if (t >= 1.0F) {
			startTime = -1;
			finish();
		}
	}

	private void finish() {
		HISTORY.addFirst(prize);
		if (HISTORY.size() > 8) {
			HISTORY.removeLast();
		}
		String money = Format.money(win);
		notice = switch (prize) {
			case LOSE -> Component.translatable("wheel.digtothecenter.prize.lose", Format.money(bet));
			case X2, X3, X5, X10 -> Component.translatable("wheel.digtothecenter.prize.win", prize.multiplier, money);
			case AGAIN -> Component.translatable("wheel.digtothecenter.prize.again");
			case ORE -> Component.translatable("wheel.digtothecenter.prize.ore", extra);
			case RUSH -> Component.translatable("wheel.digtothecenter.prize.rush");
			case RELIC -> Component.translatable("wheel.digtothecenter.prize.relic");
			case AMBUSH -> Component.translatable("wheel.digtothecenter.prize.ambush");
			case JACKPOT -> Component.translatable("wheel.digtothecenter.prize.jackpot", money);
		};
		noticeColor = prize == Wheel.Prize.LOSE || prize == Wheel.Prize.AMBUSH ? Ui.RED : Ui.GREEN;
		stake = prize.multiplier >= 2 || prize == Wheel.Prize.JACKPOT ? win : 0;
		if (noticeColor == Ui.GREEN && prize != Wheel.Prize.AGAIN) {
			celebrate(prize.multiplier >= 2 ? "x" + prize.multiplier : prize == Wheel.Prize.JACKPOT ? "JACKPOT" : "");
		} else {
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.0F));
		}
	}

	private void celebrate(String text) {
		celebrate = true;
		stamp = text;
		resultTime = Util.getMillis();
		confetti.restart();
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.0F));
	}

	private static int color(Wheel.Prize p) {
		return switch (p) {
			case LOSE -> 0xFF6E3A5E;
			case X2 -> 0xFF30AA5C;
			case X3 -> 0xFF24A0BE;
			case X5 -> 0xFF486AEB;
			case X10, JACKPOT -> 0xFFF5AA1E;
			case AGAIN -> 0xFF828CAA;
			case ORE -> 0xFFBE6E3C;
			case RUSH -> 0xFFF06428;
			case RELIC -> 0xFF9646D2;
			case AMBUSH -> 0xFF961C28;
		};
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.renderBackground(g, mouseX, mouseY, delta);
		animate();
		long now = Util.getMillis();
		Ui.panel(g, left, top, W, H, Ui.PURPLE);
		g.drawString(font, title, left + 10, top + 9, Ui.GOLD, true);
		String money = Format.money(shownBalance);
		int chip = font.width(money) + 30;
		Ui.pill(g, left + W - 8 - chip, top + 5, chip, 16, 0xFF1C4A2A);
		Ui.icon(g, "coin", left + W - 6 - chip, top + 6, 14);
		g.drawString(font, money, left + W - chip + 12, top + 9, Ui.GREEN, true);

		int cx = left + W / 2;
		int cy = top + 108;
		// Джекпот над колесом переливается.
		Component pot = Component.translatable("wheel.digtothecenter.jackpot", Format.money(jackpot));
		int potW = font.width(pot) + 20;
		Ui.glow(g, cx, top + 14, potW / 2 + 8, 0x50FFD447);
		Ui.pill(g, cx - potW / 2, top + 6, potW, 15, 0xFF4A3410);
		g.drawCenteredString(font, pot, cx, top + 10, now / 400 % 2 == 0 ? Ui.GOLD : 0xFFFFF2B0);

		Ui.glow(g, cx, cy, SIZE / 2 + 26, startTime >= 0 ? 0x90C78BFF : 0x50C78BFF);
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate((float) Math.toRadians(angle % 360));
		g.blit(RenderPipelines.GUI_TEXTURED, Ui.tex("wheel"), -SIZE / 2, -SIZE / 2, 0.0F, 0.0F, SIZE, SIZE, 512, 512, 512, 512);
		g.pose().popMatrix();

		// Лампочки по ободу: бегут быстрее, пока колесо крутится.
		int phase = (int) (now / (startTime >= 0 ? 80 : 420));
		for (int i = 0; i < 20; i++) {
			double a = i * Math.PI / 10;
			int x = cx + (int) Math.round(Math.sin(a) * (SIZE / 2 - 3));
			int y = cy - (int) Math.round(Math.cos(a) * (SIZE / 2 - 3));
			if ((i + phase) % 3 == 0) {
				Ui.glow(g, x, y, 7, 0xE0FFF2B0);
			}
			Ui.pill(g, x - 2, y - 2, 4, 4, (i + phase) % 3 == 0 ? Ui.WHITE : 0xFF8A6A20);
		}
		// Указатель дёргается на каждом секторе.
		float kick = now - tickTime < 70 ? 14 : 0;
		Ui.arrow(g, cx, cy - SIZE / 2 - 1, 180 - kick, 24, 0xFFFF3850);

		// Слева — прошлые результаты.
		g.drawString(font, Component.translatable("wheel.digtothecenter.history"), left + 12, top + 30, Ui.GRAY, false);
		int row = 0;
		for (Wheel.Prize p : HISTORY) {
			int y = top + 42 + 17 * row++;
			Ui.pill(g, left + 12, y, 52, 14, color(p));
			Component label = p.multiplier >= 2 ? Component.literal("x" + p.multiplier)
					: Component.literal(p == Wheel.Prize.LOSE ? "x0" : p == Wheel.Prize.AGAIN ? "↻"
							: "★");
			g.drawCenteredString(font, label, left + 38, y + 3, Ui.WHITE);
		}
		// Справа — что вообще можно выиграть.
		g.drawString(font, Component.translatable("wheel.digtothecenter.prizes"), left + W - 96, top + 30, Ui.GRAY, false);
		Wheel.Prize[] legend = {Wheel.Prize.X2, Wheel.Prize.JACKPOT, Wheel.Prize.RELIC, Wheel.Prize.ORE, Wheel.Prize.RUSH, Wheel.Prize.AMBUSH};
		String[] keys = {"money", "jackpot", "relic", "ore", "rush", "ambush"};
		for (int i = 0; i < legend.length; i++) {
			int y = top + 42 + 17 * i;
			Ui.pill(g, left + W - 96, y + 2, 9, 9, color(legend[i]));
			g.drawString(font, Component.translatable("wheel.digtothecenter.info." + keys[i]), left + W - 84, y + 3, Ui.WHITE, false);
		}
		g.drawCenteredString(font, Component.translatable("wheel.digtothecenter.big", Format.money(Wheel.BIG_BET)), cx, top + H + 4, Ui.GRAY);

		// Монетка «удвоить»: переворачивается, пока не выпадет.
		if (flipTime >= 0) {
			float t = (now - flipTime) / (float) FLIP;
			float squash = Math.abs((float) Math.cos(t * Math.PI * 7));
			g.pose().pushMatrix();
			g.pose().translate(cx, cy - (float) Math.sin(t * Math.PI) * 30);
			g.pose().scale(Math.max(0.08F, squash), 1);
			Ui.icon(g, "coin", -28, -28, 56);
			g.pose().popMatrix();
		}
		if (!gamble.visible) {
			g.drawCenteredString(font, notice, cx, top + 198, noticeColor);
		} else {
			g.drawCenteredString(font, notice, cx, top + 184, noticeColor);
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		if (!celebrate) {
			return;
		}
		confetti.render(g, width, height, false);
		long age = Util.getMillis() - resultTime;
		if (age < 2200 && !stamp.isEmpty()) {
			float scale = 3.0F + (float) Math.max(0, 1.0 - age / 250.0) * 3;
			g.pose().pushMatrix();
			g.pose().translate(width / 2.0F, top + 108);
			Ui.glow(g, 0, 0, 60, 0xC0000000);
			g.pose().scale(scale, scale);
			g.drawCenteredString(font, stamp, 0, -4, Ui.GOLD);
			g.pose().popMatrix();
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
