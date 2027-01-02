package dev.digtothecenter.client;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import dev.digtothecenter.core.Cost;
import dev.digtothecenter.core.Forge;
import dev.digtothecenter.core.Format;
import dev.digtothecenter.core.Gear;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.data.HudView;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.net.Payloads;

/** Карточка ветки прокачки: что есть сейчас, что станет и сколько стоит. */
class GearCard extends AbstractWidget {
	final Gear gear;

	GearCard(int x, int y, int w, int h, Gear gear) {
		super(x, y, w, h, Component.translatable("gear.digtothecenter." + gear.id));
		this.gear = gear;
	}

	@Override
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
		ClientPlayNetworking.send(new Payloads.Action("gear", gear.ordinal()));
	}

	static String effect(Gear gear, PlayerData data) {
		return switch (gear) {
			case POWER -> "+" + Math.round(data.powerBonus() * 100) + "%";
			case BLADE -> Long.toString(Math.round(data.attackDamage()));
			case HEALTH -> Integer.toString((20 + data.bonusHealth()) / 2);
			case BACKPACK -> Integer.toString(data.capacity());
			case FORTUNE -> Math.round(data.luck() * 100) + "%";
			case GREED -> String.format(Locale.ROOT, "x%.1f", data.sellFactor());
			case CATALYST -> "+" + Math.round((data.abilityPower() - 1) * 100) + "%";
			case BOOTS -> "+" + Math.round(data.speedBonus() * 100) + "%";
			case ARMOR -> "-" + Math.round((1 - data.damageFactor()) * 100) + "%";
			case SUIT -> Integer.toString(data.heatShield());
		};
	}

	@Override
	protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) {
			return;
		}
		Font font = client.font;
		PlayerData data = ModData.get(client.player);
		long balance = client.player.getAttachedOrElse(ModData.VIEW, HudView.EMPTY).balance();
		int level = data.gear(gear);
		Cost cost = gear.cost(level);
		boolean can = cost != null && Forge.affordable(data, balance, cost);
		active = can;
		int x = getX();
		int y = getY();
		Ui.box(g, can && isHovered() ? "button_hover" : "button", x, y, width, height);
		if (cost == null) {
			Ui.frame(g, x, y, width, height, Ui.GOLD);
		} else if (can) {
			Ui.frame(g, x, y, width, height, isHovered() ? Ui.WHITE : Ui.GREEN);
		}
		Ui.icon(g, "gear/" + gear.id, x + 5, y + 5, 22);
		int textX = x + 31;
		g.drawString(font, getMessage(), textX, y + 4, Ui.WHITE, true);
		// Уровни — отдельными делениями.
		int step = Math.min(9, 54 / gear.maxLevel);
		int px = x + width - 6 - step * gear.maxLevel;
		for (int i = 0; i < gear.maxLevel; i++) {
			Ui.pill(g, px + step * i, y + 5, step - 1, 5, i < level ? Ui.GOLD : 0xFF0B0C14);
		}
		String now = effect(gear, data);
		Component what = Component.translatable("gear.digtothecenter." + gear.id + ".desc",
				cost == null ? now : now + " → " + effect(gear, data.levelUp(gear)));
		g.drawString(font, what, textX, y + 14, 0xFFBFD4FF, false);
		if (cost == null) {
			g.drawString(font, Component.translatable("shop.digtothecenter.max"), textX, y + 24, Ui.GOLD, false);
			return;
		}
		Ui.icon(g, "coin", textX, y + 23, 9);
		String money = Format.money(cost.coins());
		g.drawString(font, money, textX + 11, y + 24, balance >= cost.coins() ? Ui.GREEN : Ui.RED, false);
		int ox = textX + 18 + font.width(money);
		Ui.icon(g, "ore/" + cost.ore().id, ox, y + 22, 11);
		int have = data.total(cost.ore());
		g.drawString(font, Math.min(have, cost.count()) + "/" + cost.count(), ox + 13, y + 24,
				have >= cost.count() ? Ui.GREEN : Ui.RED, false);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
