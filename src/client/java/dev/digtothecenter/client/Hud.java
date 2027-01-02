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

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Ability;
import dev.digtothecenter.core.Format;
import dev.digtothecenter.core.Offering;
import dev.digtothecenter.core.Ore;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.Site;
import dev.digtothecenter.core.Zone;
import dev.digtothecenter.data.HudView;
import dev.digtothecenter.data.ModData;

/** Деньги, рюкзак и цель слева, шкала глубины справа, способности внизу справа. */
final class Hud {
	private static final int W = 164;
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
		Ui.icon(g, "coin", 9, 7, 16);
		g.drawString(font, Format.money(view.balance()) + " $", 29, 11, Ui.GREEN, true);
		boolean full = data.bagSize() >= data.capacity();
		Ui.icon(g, "bag", 9, 25, 14);
		g.drawString(font, Component.translatable("hud.digtothecenter.bag", data.bagSize(), data.capacity()), 27, 26,
				full ? 0xFFFF5050 : Ui.WHITE, true);
		Ui.bar(g, 27, 36, W - 31, 5, (double) data.bagSize() / data.capacity(), full ? 0xFFFF5050 : 0xFF4FA8FF);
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

	/** Что делать сейчас: осколки, кузница и святилище зоны, плата алтарю. */
	private static int objective(GuiGraphics g, Font font, HudView view, int y) {
		boolean active = !view.coreDead() && view.opened() < 6;
		int color = 0xFF5AE1EB;
		Component text;
		int found = 0;
		if (view.coreDead()) {
			text = Component.translatable("hud.digtothecenter.goal.done");
			color = Ui.GOLD;
		} else if (!active) {
			text = Component.translatable("hud.digtothecenter.goal.core");
			color = 0xFFFF7A30;
		} else {
			for (Site site : Site.of(view.opened())) {
				found += site.claimed(view.claimed()) ? 1 : 0;
			}
			boolean ready = view.shards() >= 3 && found == 2 && view.offeredCommon() >= Offering.COMMON
					&& view.offeredRare() >= Offering.RARE;
			text = Component.translatable(ready ? "hud.digtothecenter.goal.altar" : "hud.digtothecenter.goal.shards", view.shards());
			color = ready ? Ui.GOLD : color;
		}
		boolean shard = active && view.shard().distance() >= 0;
		boolean site = active && view.site().distance() >= 0;
		int h = 18 + (active ? 34 : 0) + (shard ? 18 : 0) + (site ? 26 : 0);
		Ui.panel(g, 4, y, W, h, color);
		g.drawString(font, text, 10, y + 5, color, true);
		int line = y + 17;
		if (shard) {
			target(g, font, view.shard(), line, 0xFF5AE1EB);
			line += 18;
		}
		if (active) {
			g.drawString(font, Component.translatable("hud.digtothecenter.goal.sites", found), 10, line,
					found == 2 ? Ui.GREEN : Ui.PURPLE, true);
			line += 11;
		}
		if (site) {
			Site next = Site.values()[view.site().id()];
			int tint = next.forge() ? Ui.GOLD : Ui.PURPLE;
			Ui.icon(g, next.forge() ? "forge" : "shrine", W - 18, line - 1, 16);
			g.drawString(font, Component.translatable("site.digtothecenter." + next.id()), 10, line, tint, false);
			target(g, font, view.site(), line + 9, tint);
			line += 26;
		}
		if (active) {
			Zone zone = Zone.byIndex(view.opened());
			offer(g, font, zone.common(), view.offeredCommon(), Offering.COMMON, line);
			offer(g, font, zone.rare(), view.offeredRare(), Offering.RARE, line + 11);
		}
		return y + h + 3;
	}

	/** Стрелка и расстояние: 0 градусов — прямо по взгляду. */
	private static void target(GuiGraphics g, Font font, HudView.Target target, int y, int color) {
		Ui.arrow(g, 18, y + 7, target.angle(), 16, color);
		String side = target.dy() < -1 ? "  ▼ " + -target.dy() : target.dy() > 1 ? "  ▲ " + target.dy() : "";
		g.drawString(font, Component.translatable("hud.digtothecenter.radar", target.distance(), side), 31, y + 3, Ui.WHITE, true);
	}

	private static void offer(GuiGraphics g, Font font, Ore ore, int have, int need, int y) {
		int color = have >= need ? Ui.GREEN : Ui.WHITE;
		Ui.icon(g, "ore/" + ore.id, 9, y - 1, 11);
		g.drawString(font, Component.translatable("ore.digtothecenter." + ore.id), 22, y, color, true);
		String count = have + "/" + need;
		g.drawString(font, count, W - 2 - font.width(count), y, color, true);
	}

	private static void abilities(GuiGraphics g, Font font, PlayerData data, HudView view) {
		int x = g.guiWidth() - 8;
		int y = g.guiHeight() - 38;
		Ability[] all = Ability.values();
		for (int i = all.length - 1; i >= 0; i--) {
			Ability ability = all[i];
			int level = data.ability(ability);
			if (level <= 0) {
				continue;
			}
			x -= 31;
			int cooldown = view.cooldown(i);
			boolean ready = cooldown == 0;
			if (ready) {
				Ui.glow(g, x + 14, y + 14, 22, 0x70C78BFF);
			}
			Ui.panel(g, x, y, 28, 34, ready ? Ui.PURPLE : 0xFF44486A);
			Ui.icon(g, "ability/" + ability.id, x + 3, y + 2, 22, ready ? Ui.WHITE : 0xFF707080);
			if (cooldown > 0) {
				Ui.bar(g, x + 3, y + 21, 22, 4, 1 - cooldown / 100.0, Ui.PURPLE);
			}
			if (level > 1) {
				g.drawString(font, "II", x + 20, y + 2, Ui.GOLD, true);
			}
			g.drawCenteredString(font, DigToTheCenterClient.abilityKey(ability), x + 14, y + 25, ready ? Ui.WHITE : Ui.GRAY);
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
