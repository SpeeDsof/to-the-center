package dev.digtothecenter.client;

import java.util.Locale;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Ability;
import dev.digtothecenter.core.Format;
import dev.digtothecenter.core.Offering;
import dev.digtothecenter.core.Ore;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.Zone;
import dev.digtothecenter.data.HudView;
import dev.digtothecenter.data.ModData;

/** Деньги, рюкзак и цель слева, шкала глубины справа, способности внизу справа. */
final class Hud {
	private static final int W = 150;
	private static final int GAUGE = 132;
	private static boolean visible = true;
	private static long lastMoney = -1;
	private static long gain;
	private static long gainTime;
	private static int lastZone = -1;
	private static long bannerTime;

	private Hud() {
	}

	static void toggle() {
		visible = !visible;
	}

	static void render(GuiGraphics g, DeltaTracker tickCounter) {
		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client.player;
		if (!visible || player == null || client.screen != null || client.options.hideGui
				|| client.getDebugOverlay().showDebugScreen() || player.level().dimension() != DigToTheCenter.MINE) {
			return;
		}
		Font font = client.font;
		PlayerData data = ModData.get(player);
		HudView view = player.getAttachedOrElse(ModData.VIEW, HudView.EMPTY);
		int depth = Shaft.depthOf(player.getY());

		// В залах и на арене сверху полоса босса: панели уезжают под неё.
		boolean bossBar = depth > Shaft.ARENA_TOP || depth > 0 && (depth - 1) % Shaft.ZONE_HEIGHT >= Shaft.ZONE_MINE;
		g.pose().pushMatrix();
		g.pose().translate(0, bossBar ? 20 : 0);
		Ui.panel(g, 4, 4, W, 42, Ui.GOLD);
		g.renderItem(new ItemStack(Items.GOLD_INGOT), 8, 7);
		g.drawString(font, Format.money(view.balance()) + " $", 28, 11, Ui.GREEN, true);
		boolean full = data.bagSize() >= data.capacity();
		int bagColor = full ? 0xFFFF5050 : 0xFF4FA8FF;
		g.drawString(font, Component.translatable("hud.digtothecenter.bag", data.bagSize(), data.capacity()), 10, 26,
				full ? 0xFFFF5050 : Ui.WHITE, true);
		Ui.bar(g, 10, 37, W - 12, 4, (double) data.bagSize() / data.capacity(), bagColor);

		int y = objective(g, font, view, 49);
		if (view.heat() > 0) {
			boolean hot = view.heat() >= 80 && Util.getMillis() / 300 % 2 == 0;
			Ui.panel(g, 4, y, W, 14, 0xFFFF7A30);
			g.drawString(font, Component.translatable("hud.digtothecenter.heat"), 9, y + 3, hot ? Ui.WHITE : 0xFFFF9A3C, true);
			Ui.bar(g, 48, y + 4, W - 50, 6, view.heat() / 100.0, view.heat() >= 80 ? 0xFFFF4020 : 0xFFFF9A3C);
			y += 17;
		}
		if (data.picks() > 0) {
			g.drawString(font, Component.translatable("hud.digtothecenter.relic_waiting", data.picks()), 6, y + 1,
					Util.getMillis() / 400 % 2 == 0 ? Ui.GOLD : Ui.WHITE, true);
		}
		g.pose().popMatrix();

		Toasts.render(g, font);
		abilities(g, font, data, view);
		bonuses(g, font, data, view);
		banner(g, font, depth);
		gauge(g, font, view, depth, g.guiWidth());
	}

	/** Что делать сейчас, и стрелка к ближайшему осколку. */
	private static int objective(GuiGraphics g, Font font, HudView view, int y) {
		Component text;
		int color = 0xFF5AE1EB;
		boolean radar = false;
		if (view.coreDead()) {
			text = Component.translatable("hud.digtothecenter.goal.done");
			color = Ui.GOLD;
		} else if (view.opened() >= 6) {
			text = Component.translatable("hud.digtothecenter.goal.core");
			color = 0xFFFF7A30;
		} else if (view.shards() >= 3 && view.offeredCommon() >= Offering.COMMON && view.offeredRare() >= Offering.RARE) {
			text = Component.translatable("hud.digtothecenter.goal.altar");
			color = Ui.GOLD;
		} else {
			text = Component.translatable("hud.digtothecenter.goal.shards", view.shards());
			radar = view.radarDistance() >= 0;
		}
		// Плата алтарю показывается, пока печать не открыта.
		boolean offering = !view.coreDead() && view.opened() < 6;
		int h = 18 + (radar ? 18 : 0) + (offering ? 22 : 0);
		Ui.panel(g, 4, y, W, h, color);
		g.drawString(font, text, 10, y + 5, color, true);
		if (offering) {
			Zone zone = Zone.byIndex(view.opened());
			int line = y + h - 23;
			offer(g, font, zone.common(), view.offeredCommon(), Offering.COMMON, line);
			offer(g, font, zone.rare(), view.offeredRare(), Offering.RARE, line + 11);
		}
		if (radar) {
			arrow(g, 17, y + 26, view.radarAngle(), color);
			String side = view.radarDy() < -1 ? " ▼" + -view.radarDy() : view.radarDy() > 1 ? " ▲" + view.radarDy() : "";
			g.drawString(font, Component.translatable("hud.digtothecenter.radar", view.radarDistance(), side), 29, y + 22,
					Ui.WHITE, true);
		}
		return y + h + 3;
	}

	private static void offer(GuiGraphics g, Font font, Ore ore, int have, int need, int y) {
		int color = have >= need ? Ui.GREEN : Ui.WHITE;
		g.fill(10, y + 2, 15, y + 7, ore.color);
		g.drawString(font, Component.translatable("ore.digtothecenter." + ore.id), 19, y, color, true);
		String count = have + "/" + need;
		g.drawString(font, count, W - 2 - font.width(count), y, color, true);
	}

	/** Стрелка: 0 градусов — прямо по взгляду. */
	private static void arrow(GuiGraphics g, int x, int y, int angle, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().rotate((float) Math.toRadians(angle));
		for (int i = 0; i < 5; i++) {
			g.fill(-i - 1, -7 + i, i + 1, -6 + i, color);
		}
		g.fill(-1, -2, 1, 7, color);
		g.pose().popMatrix();
	}

	private static void abilities(GuiGraphics g, Font font, PlayerData data, HudView view) {
		int x = g.guiWidth() - 90;
		int y = g.guiHeight() - 34;
		for (Ability ability : Ability.values()) {
			int level = data.ability(ability);
			if (level <= 0) {
				continue;
			}
			int left = x + 29 * ability.ordinal();
			int cooldown = view.cooldown(ability.ordinal());
			boolean ready = level > 0 && cooldown == 0;
			Ui.panel(g, left, y, 26, 30, ready ? 0xFFC78BFF : 0xFF33364F);
			g.renderItem(Icons.ability(ability), left + 5, y + 4);
			if (cooldown > 0) {
				int cover = 22 * cooldown / 100;
				g.fill(left + 2, y + 2 + 22 - cover, left + 24, y + 24, 0xB0000000);
			}
			g.drawCenteredString(font, DigToTheCenterClient.abilityKey(ability),
					left + 13, y + 21, ready ? Ui.WHITE : Ui.GRAY);
		}
	}

	/** Всплывающий доход, комбо и лихорадка. */
	private static void bonuses(GuiGraphics g, Font font, PlayerData data, HudView view) {
		long now = Util.getMillis();
		long money = view.balance();
		if (lastMoney >= 0 && money > lastMoney) {
			gain = now - gainTime < 600 ? gain + money - lastMoney : money - lastMoney;
			gainTime = now;
		}
		lastMoney = money;

		int cx = g.guiWidth() / 2;
		int cy = g.guiHeight() / 2;
		long age = now - gainTime;
		if (age < 900) {
			int alpha = (int) (255 * Math.min(1.0, (900 - age) / 400.0));
			if (alpha > 8) {
				g.drawString(font, "+" + Format.money(gain) + " $", cx + 14, cy - 6 - (int) (age / 60), alpha << 24 | 0x6BE675, true);
			}
		}
		if (view.combo() > 6) {
			g.drawCenteredString(font, Component.translatable("hud.digtothecenter.combo", view.combo()), cx, cy + 18, 0xFFFF9A3C);
		}
		if (view.rushSeconds() > 0) {
			g.drawCenteredString(font, Component.translatable("hud.digtothecenter.rush", view.rushSeconds()), cx, 24,
					now / 300 % 2 == 0 ? Ui.GOLD : Ui.WHITE);
		}
	}

	/** Крупная надпись при входе в новую зону. */
	private static void banner(GuiGraphics g, Font font, int depth) {
		int zone = depth == 0 ? -1 : Shaft.zoneOf(depth - 1);
		if (zone != lastZone) {
			lastZone = zone;
			bannerTime = Util.getMillis();
		}
		long age = Util.getMillis() - bannerTime;
		if (zone < 0 || age > 2500) {
			return;
		}
		int alpha = (int) (255 * Math.min(1.0, Math.min(age / 250.0, (2500 - age) / 600.0)));
		if (alpha <= 8) {
			return;
		}
		int color = alpha << 24 | zoneColor(zone) & 0x00FFFFFF;
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2.0F, g.guiHeight() / 4.0F);
		g.pose().scale(1.6F, 1.6F);
		Component name = zoneName(zone);
		g.drawCenteredString(font, name, 0, 0, color);
		int half = font.width(name) / 2 + 8;
		g.fill(-half, 11, half, 12, color);
		g.pose().popMatrix();
	}

	private static int zoneColor(int zone) {
		return zone >= 6 ? 0xFFFF4040 : Zone.byIndex(zone).color;
	}

	private static Component zoneName(int zone) {
		return Component.translatable(zone >= 6 ? "zone.digtothecenter.core" : "zone.digtothecenter." + Zone.byIndex(zone).id);
	}

	private static void gauge(GuiGraphics g, Font font, HudView view, int depth, int screenWidth) {
		int x = screenWidth - 20;
		int y = 22;
		Ui.panel(g, x - 6, 4, 22, GAUGE + 26, Ui.GOLD);
		g.drawCenteredString(font, Shaft.percent(depth) + "%", x + 5, 9, Ui.GOLD);
		for (int i = 0; i < 6; i++) {
			int from = y + GAUGE * i / 6;
			int to = y + GAUGE * (i + 1) / 6;
			int color = zoneColor(i);
			g.fill(x, from, x + 10, to - 1, i <= view.opened() ? color : color & 0x00FFFFFF | 0x60000000);
			// Печать под зоной: красная пока закрыта.
			g.fill(x - 1, to - 1, x + 11, to, i < view.opened() ? 0xFF6BE675 : 0xFFFF4040);
		}
		int marker = y + GAUGE * Math.min(depth, Shaft.ARENA_TOP) / Shaft.ARENA_TOP;
		g.fill(x - 4, marker - 1, x + 14, marker + 1, Ui.WHITE);
		g.renderItem(new ItemStack(ModContent.CORE), x - 3, y + GAUGE + 3);

		Component name = depth == 0 ? Component.translatable("hud.digtothecenter.surface") : zoneName(Shaft.zoneOf(depth - 1));
		String meters = String.format(Locale.ROOT, "%d / %d", Math.min(depth, Shaft.ARENA_TOP), Shaft.ARENA_TOP);
		int color = depth == 0 ? Ui.WHITE : zoneColor(Shaft.zoneOf(depth - 1));
		g.drawString(font, name, x - 10 - font.width(name), 8, color, true);
		g.drawString(font, meters, x - 10 - font.width(meters), 20, Ui.WHITE, true);
	}
}
