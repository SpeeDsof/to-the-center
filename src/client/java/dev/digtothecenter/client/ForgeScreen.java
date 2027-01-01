package dev.digtothecenter.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Ability;
import dev.digtothecenter.core.Cost;
import dev.digtothecenter.core.Forge;
import dev.digtothecenter.core.Format;
import dev.digtothecenter.core.Gear;
import dev.digtothecenter.core.Offering;
import dev.digtothecenter.core.Ore;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Relic;
import dev.digtothecenter.core.Tool;
import dev.digtothecenter.core.Zone;
import dev.digtothecenter.data.HudView;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.net.Payloads;

/** Кузница: склад, инструмент, прокачка, способности и лифт. */
public class ForgeScreen extends Screen {
	private static final int W = 400;
	private static final int H = 236;

	public enum Tab {
		STOCK, TOOL, GEAR, ABILITIES, LIFT
	}

	private static Tab tab = Tab.STOCK;
	private final List<Card> cards = new ArrayList<>();
	private Component notice = Component.empty();
	private UiButton sellAll;
	private int left;
	private int top;

	/** Одна покупка: кнопка и то, что она стоит. */
	private final class Card {
		final UiButton button;
		final int index;

		Card(UiButton button, int index) {
			this.button = button;
			this.index = index;
		}
	}

	public ForgeScreen() {
		super(Component.translatable("shop.digtothecenter.title"));
	}

	public static void open(Tab wanted) {
		tab = wanted;
		net.minecraft.client.Minecraft.getInstance().setScreen(new ForgeScreen());
	}

	void showNotice(Component text) {
		notice = text;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		cards.clear();
		sellAll = null;
		for (Tab t : Tab.values()) {
			UiButton button = button(left + 8 + 77 * t.ordinal(), top + 32, 75, 17,
					Component.translatable("shop.digtothecenter.tab." + t.name().toLowerCase(Locale.ROOT)), () -> {
						tab = t;
						rebuildWidgets();
					});
			button.centered = true;
			button.active = t != tab;
		}
		switch (tab) {
			case STOCK -> {
				for (Ore ore : Ore.values()) {
					int i = ore.ordinal();
					card(left + 8 + 193 * (i % 2), top + 54 + 25 * (i / 2), 191, 24, i, () -> send("sell", i));
				}
				sellAll = button(left + 100, top + 208, 200, 20, Component.empty(), () -> send("sell", -1));
				sellAll.centered = true;
				sellAll.accent = Ui.GREEN;
			}
			case TOOL -> {
				for (Tool tool : Tool.values()) {
					card(left + 8, top + 54 + 34 * tool.ordinal(), W - 16, 32, tool.ordinal(), () -> send("tool", 0));
				}
			}
			case GEAR -> {
				for (Gear gear : Gear.values()) {
					card(left + 8, top + 54 + 29 * gear.ordinal(), W - 16, 28, gear.ordinal(),
							() -> send("gear", gear.ordinal()));
				}
			}
			case ABILITIES -> {
				for (Ability ability : Ability.values()) {
					card(left + 8, top + 56 + 52 * ability.ordinal(), W - 16, 46, ability.ordinal(),
							() -> send("ability", ability.ordinal()));
				}
			}
			case LIFT -> {
				for (int i = 0; i <= Zone.values().length; i++) {
					int zone = i;
					card(left + 8, top + 54 + 25 * i, W - 16, 24, i, () -> {
						send("lift", zone);
						onClose();
					});
				}
			}
		}
		update();
	}

	private void card(int x, int y, int w, int h, int index, Runnable action) {
		cards.add(new Card(button(x, y, w, h, Component.empty(), action), index));
	}

	private UiButton button(int x, int y, int w, int h, Component title, Runnable action) {
		return addRenderableWidget(new UiButton(x, y, w, h, title, action));
	}

	private static void send(String action, int arg) {
		ClientPlayNetworking.send(new Payloads.Action(action, arg));
	}

	private PlayerData data() {
		return ModData.get(minecraft.player);
	}

	private HudView view() {
		return minecraft.player.getAttachedOrElse(ModData.VIEW, HudView.EMPTY);
	}

	@Override
	public void tick() {
		update();
	}

	private void update() {
		if (minecraft.player == null) {
			return;
		}
		PlayerData data = data();
		long balance = view().balance();
		for (Card card : cards) {
			UiButton b = card.button;
			switch (tab) {
				case STOCK -> stock(b, Ore.values()[card.index], data, view().opened());
				case TOOL -> tool(b, Tool.values()[card.index], data, balance);
				case GEAR -> gear(b, Gear.values()[card.index], data, balance);
				case ABILITIES -> ability(b, Ability.values()[card.index], data, balance);
				case LIFT -> lift(b, card.index);
			}
		}
		if (sellAll != null) {
			long value = Forge.stockValue(data, view().opened());
			sellAll.setMessage(Component.translatable("shop.digtothecenter.sell_all", Format.money(value)));
			sellAll.active = value > 0;
		}
	}

	private static void stock(UiButton b, Ore ore, PlayerData data, int opened) {
		int count = data.total(ore);
		int sell = Forge.sellable(data, ore, opened);
		int reserve = Offering.reserve(ore, opened);
		b.icon = Icons.ore(ore);
		b.accent = ore.color;
		b.setMessage(Component.translatable("shop.digtothecenter.stock",
				Component.translatable("ore.digtothecenter." + ore.id), count));
		Component each = Component.translatable("shop.digtothecenter.each", Format.money(Forge.price(data, ore, 1)));
		b.subtitle = reserve > 0 ? Component.translatable("shop.digtothecenter.kept", each, Math.min(count, reserve), reserve) : each;
		b.right = sell > 0 ? Component.literal("+" + Format.money(Forge.price(data, ore, sell)) + " $") : Component.literal("—");
		b.rightColor = sell > 0 ? Ui.GREEN : Ui.GRAY;
		b.active = sell > 0;
	}

	/** «1.2K $ + 25 Медь (12/25)». */
	private static Component price(Cost cost, PlayerData data) {
		Component money = Component.literal(Format.money(cost.coins()) + " $");
		if (cost.ore() == null) {
			return money;
		}
		return Component.translatable("shop.digtothecenter.price", money,
				Component.translatable("ore.digtothecenter." + cost.ore().id),
				Math.min(data.total(cost.ore()), cost.count()), cost.count());
	}

	private static void buyable(UiButton b, Cost cost, PlayerData data, long balance) {
		boolean can = Forge.affordable(data, balance, cost);
		b.right = Component.translatable(can ? "shop.digtothecenter.buy" : "shop.digtothecenter.need");
		b.rightColor = can ? Ui.GREEN : 0xFFFF7070;
		b.active = can;
	}

	private static void tool(UiButton b, Tool tool, PlayerData data, long balance) {
		b.icon = new ItemStack(ModContent.TOOLS.get(tool));
		b.accent = 0xFF9FD8FF;
		b.setMessage(Component.translatable("item.digtothecenter." + tool.id));
		b.subtitle = Component.translatable("tool.digtothecenter." + tool.id);
		if (tool.ordinal() <= data.tool()) {
			b.right = Component.literal("✔");
			b.rightColor = Ui.GREEN;
			b.active = false;
		} else if (tool.ordinal() == data.tool() + 1) {
			buyable(b, tool.cost, data, balance);
			b.subtitle = price(tool.cost, data);
		} else {
			b.right = price(tool.cost, data);
			b.rightColor = Ui.GRAY;
			b.active = false;
		}
	}

	private static String effect(Gear gear, PlayerData data) {
		return switch (gear) {
			case POWER -> "+" + Math.round(data.powerBonus() * 100) + "%";
			case BACKPACK -> Integer.toString(data.capacity());
			case GREED -> String.format(Locale.ROOT, "x%.2f", data.sellFactor());
			case BOOTS -> "+" + Math.round(data.speedBonus() * 100) + "%";
			case ARMOR -> "-" + Math.round((1 - data.damageFactor()) * 100) + "%";
			case SUIT -> Integer.toString(data.heatShield());
		};
	}

	private static void gear(UiButton b, Gear gear, PlayerData data, long balance) {
		int level = data.gear(gear);
		Cost cost = gear.cost(level);
		b.icon = Icons.gear(gear);
		b.setMessage(Component.translatable("shop.digtothecenter.upgrade_name",
				Component.translatable("gear.digtothecenter." + gear.id), level, gear.maxLevel));
		b.progress = (double) level / gear.maxLevel;
		String now = effect(gear, data);
		Component what = Component.translatable("gear.digtothecenter." + gear.id + ".desc",
				cost == null ? now : now + " → " + effect(gear, data.levelUp(gear)));
		if (cost == null) {
			b.subtitle = what;
			b.right = Component.literal("MAX");
			b.rightColor = Ui.GOLD;
			b.active = false;
		} else {
			b.subtitle = Component.translatable("shop.digtothecenter.effect_price", what, price(cost, data));
			buyable(b, cost, data, balance);
		}
	}

	private static void ability(UiButton b, Ability ability, PlayerData data, long balance) {
		int level = data.ability(ability);
		Cost cost = ability.cost(level);
		b.icon = Icons.ability(ability);
		b.accent = 0xFFC78BFF;
		b.setMessage(Component.translatable("shop.digtothecenter.ability_name",
				Component.translatable("ability.digtothecenter." + ability.id), level, Ability.MAX_LEVEL,
				DigToTheCenterClient.abilityKey(ability)));
		b.progress = (double) level / Ability.MAX_LEVEL;
		b.detail = Component.translatable("ability.digtothecenter." + ability.id + ".desc");
		if (cost == null) {
			b.subtitle = Component.empty();
			b.right = Component.literal("MAX");
			b.rightColor = Ui.GOLD;
			b.active = false;
		} else {
			b.subtitle = price(cost, data);
			buyable(b, cost, data, balance);
		}
	}

	private void lift(UiButton b, int zone) {
		boolean arena = zone == Zone.values().length;
		boolean open = zone <= view().opened();
		b.accent = arena ? 0xFFFF5050 : Zone.values()[zone].color;
		b.icon = new ItemStack(arena ? ModContent.CORE : ModContent.ROCKS.get(Zone.values()[zone]));
		b.setMessage(Component.translatable(arena ? "zone.digtothecenter.core" : "zone.digtothecenter." + Zone.values()[zone].id));
		b.subtitle = arena ? Component.empty() : Component.translatable("shop.digtothecenter.ores",
				Component.translatable("ore.digtothecenter." + Zone.values()[zone].common().id),
				Component.translatable("ore.digtothecenter." + Zone.values()[zone].rare().id));
		b.right = open ? Component.literal("▼") : Component.translatable("shop.digtothecenter.sealed");
		b.rightColor = open ? Ui.GREEN : 0xFFFF7070;
		b.active = open;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.renderBackground(g, mouseX, mouseY, delta);
		Ui.panel(g, left, top, W, H, Ui.GOLD);
		g.drawString(font, title, left + 10, top + 8, Ui.GOLD, true);
		g.drawString(font, notice, left + 10, top + 20, Ui.WHITE, false);
		if (minecraft.player == null) {
			return;
		}
		String money = Format.money(view().balance()) + " $";
		int chip = font.width(money) + 14;
		g.fill(left + W - 8 - chip, top + 6, left + W - 8, top + 20, 0xFF12351C);
		Ui.frame(g, left + W - 8 - chip, top + 6, chip, 14, Ui.GREEN);
		g.drawString(font, money, left + W - 1 - chip, top + 9, Ui.GREEN, true);
		// Собранные реликвии под деньгами.
		PlayerData data = data();
		int x = left + W - 26;
		for (Relic relic : Relic.values()) {
			if (data.has(relic) && x > left + 150) {
				g.pose().pushMatrix();
				g.pose().translate(x + 4, top + 20);
				g.pose().scale(0.6F, 0.6F);
				g.renderItem(Icons.relic(relic), 0, 0);
				g.pose().popMatrix();
				x -= 11;
			}
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
