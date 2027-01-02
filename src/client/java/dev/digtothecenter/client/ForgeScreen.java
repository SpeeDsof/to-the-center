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
import dev.digtothecenter.core.Forge;
import dev.digtothecenter.core.Format;
import dev.digtothecenter.core.Gear;
import dev.digtothecenter.core.Offering;
import dev.digtothecenter.core.Ore;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Relic;
import dev.digtothecenter.core.Site;
import dev.digtothecenter.core.Zone;
import dev.digtothecenter.data.HudView;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.net.Payloads;

/** Лавка: склад, находки, прокачка и лифт. */
public class ForgeScreen extends Screen {
	private static final int W = 400;
	private static final int H = 238;

	public enum Tab {
		STOCK, FINDS, GEAR, LIFT
	}

	private static Tab tab = Tab.STOCK;
	/** Кнопки вкладки и номер того, что каждая показывает. */
	private final List<UiButton> cards = new ArrayList<>();
	private final List<GearCard> gears = new ArrayList<>();
	private Component notice = Component.empty();
	private UiButton sellAll;
	private int left;
	private int top;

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
		gears.clear();
		sellAll = null;
		for (Tab t : Tab.values()) {
			UiButton button = button(left + 8 + 96 * t.ordinal(), top + 32, 94, 18,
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
					cards.add(button(left + 8 + 193 * (i % 2), top + 54 + 26 * (i / 2), 191, 25, Component.empty(), () -> send("sell", i)));
				}
				sellAll = button(left + 100, top + 213, 200, 20, Component.empty(), () -> send("sell", -1));
				sellAll.centered = true;
				sellAll.accent = Ui.GREEN;
			}
			case FINDS -> {
				for (Site site : Site.values()) {
					int i = site.ordinal();
					cards.add(button(left + 8 + 193 * (i % 2), top + 54 + 26 * (i / 2), 191, 25, Component.empty(), () -> {
					}));
				}
			}
			case GEAR -> {
				for (Gear gear : Gear.values()) {
					int i = gear.ordinal();
					gears.add(addRenderableWidget(new GearCard(left + 8 + 193 * (i % 2), top + 53 + 34 * (i / 2), 191, 33, gear)));
				}
			}
			case LIFT -> {
				for (int i = 0; i <= Zone.values().length; i++) {
					int zone = i;
					cards.add(button(left + 8, top + 54 + 25 * i, W - 16, 24, Component.empty(), () -> {
						send("lift", zone);
						onClose();
					}));
				}
			}
		}
		update();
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
		for (int i = 0; i < cards.size(); i++) {
			UiButton b = cards.get(i);
			switch (tab) {
				case STOCK -> stock(b, Ore.values()[i], data, view().opened());
				case FINDS -> find(b, Site.values()[i], view().claimed());
				case LIFT -> lift(b, i);
				default -> {
				}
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
		b.icon = "ore/" + ore.id;
		b.accent = ore.color;
		b.setMessage(Component.translatable("shop.digtothecenter.stock",
				Component.translatable("ore.digtothecenter." + ore.id), count));
		Component each = Component.translatable("shop.digtothecenter.each", Format.money(Forge.price(data, ore, 1)));
		b.subtitle = reserve > 0 ? Component.translatable("shop.digtothecenter.kept", each, Math.min(count, reserve), reserve) : each;
		b.right = sell > 0 ? Component.literal("+" + Format.money(Forge.price(data, ore, sell)) + " $") : Component.literal("—");
		b.rightColor = sell > 0 ? Ui.GREEN : Ui.GRAY;
		b.active = sell > 0;
	}

	/** Кузница или святилище: добыто или в какой зоне ждёт. */
	private static void find(UiButton b, Site site, int claimed) {
		boolean got = site.claimed(claimed);
		if (site.forge()) {
			b.item = new ItemStack(ModContent.TOOLS.get(site.tool));
			b.setMessage(Component.translatable("item.digtothecenter." + site.tool.id));
		} else {
			b.icon = "ability/" + site.ability.id;
			b.setMessage(Component.translatable("ability.digtothecenter.level",
					Component.translatable("ability.digtothecenter." + site.ability.id), site.level));
		}
		b.subtitle = got ? Component.translatable("site.digtothecenter." + site.id())
				: Component.translatable("shop.digtothecenter.deep",
						Component.translatable("zone.digtothecenter." + Zone.byIndex(site.zone).id));
		b.subtitleColor = got ? 0xFFBFD4FF : Zone.byIndex(site.zone).color;
		b.right = got ? Component.literal("✔") : Component.empty();
		b.rightColor = Ui.GREEN;
		b.accent = site.forge() ? Ui.GOLD : Ui.PURPLE;
		b.active = got;
	}

	private void lift(UiButton b, int zone) {
		boolean arena = zone == Zone.values().length;
		boolean open = zone <= view().opened();
		b.accent = arena ? 0xFFFF5050 : Zone.values()[zone].color;
		b.item = new ItemStack(arena ? ModContent.CORE : ModContent.ROCKS.get(Zone.values()[zone]));
		b.setMessage(Component.translatable(arena ? "zone.digtothecenter.core" : "zone.digtothecenter." + Zone.values()[zone].id));
		b.subtitle = arena ? Component.empty() : Component.translatable("shop.digtothecenter.ores",
				Component.translatable("ore.digtothecenter." + Zone.values()[zone].common().id),
				Component.translatable("ore.digtothecenter." + Zone.values()[zone].rare().id));
		b.right = open ? Component.literal("▼") : Component.translatable("shop.digtothecenter.sealed");
		b.rightColor = open ? Ui.GREEN : Ui.RED;
		b.active = open;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.renderBackground(g, mouseX, mouseY, delta);
		Ui.panel(g, left, top, W, H, Ui.GOLD);
		Ui.glow(g, left + 20, top + 15, 24, 0x60FFD447);
		Ui.icon(g, "forge", left + 8, top + 5, 22);
		g.drawString(font, title, left + 34, top + 8, Ui.GOLD, true);
		g.drawString(font, notice, left + 34, top + 20, Ui.WHITE, false);
		if (minecraft.player == null) {
			return;
		}
		String money = Format.money(view().balance());
		int chip = font.width(money) + 30;
		Ui.pill(g, left + W - 8 - chip, top + 6, chip, 16, 0xFF1C4A2A);
		Ui.icon(g, "coin", left + W - 6 - chip, top + 7, 14);
		g.drawString(font, money, left + W - chip + 12, top + 10, Ui.GREEN, true);
		// Собранные реликвии рядом с деньгами.
		PlayerData data = data();
		int x = left + W - chip - 24;
		for (Relic relic : Relic.values()) {
			if (data.has(relic) && x > left + 130) {
				Ui.icon(g, "relic/" + relic.id(), x, top + 6, 15);
				x -= 12;
			}
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		// Подсказка о вехе ветки под курсором.
		for (GearCard card : gears) {
			if (card.isHovered() && card.gear.milestone() > 0 || card.isHovered() && card.gear == Gear.BLADE) {
				Component perk = Component.translatable("gear.digtothecenter." + card.gear.id + ".perk");
				g.drawCenteredString(font, perk, left + W / 2, top + H - 12, Ui.PURPLE);
			}
		}
		if (tab == Tab.FINDS) {
			for (int i = 0; i < cards.size(); i++) {
				Site site = Site.values()[i];
				if (cards.get(i).isHovered() && !site.forge()) {
					g.drawCenteredString(font, Component.translatable("ability.digtothecenter." + site.ability.id + ".desc")
							.append(" — ").append(Component.translatable("shop.digtothecenter.key",
									DigToTheCenterClient.abilityKey(site.ability))), left + W / 2, top + H - 12, Ui.PURPLE);
				}
			}
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
