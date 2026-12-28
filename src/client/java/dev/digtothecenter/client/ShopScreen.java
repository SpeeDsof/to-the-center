package dev.digtothecenter.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Economy;
import dev.digtothecenter.core.Format;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.ToolTier;
import dev.digtothecenter.core.Upgrade;
import dev.digtothecenter.data.HudView;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.net.Payloads;

public class ShopScreen extends Screen {
	private static final int W = 340;
	private static final int H = 228;

	private enum Tab {
		SELL, UPGRADES, TOOLS
	}

	private static Tab tab = Tab.SELL;
	private final List<UiButton> tabs = new ArrayList<>();
	private final List<UiButton> rows = new ArrayList<>();
	private UiButton sell;
	private Component notice = Component.empty();
	private int left;
	private int top;

	public ShopScreen() {
		super(Component.translatable("shop.digtothecenter.title"));
	}

	void showNotice(Component text) {
		notice = text;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		tabs.clear();
		rows.clear();
		sell = null;
		for (Tab t : Tab.values()) {
			UiButton button = button(left + 8 + 109 * t.ordinal(), top + 32, 106, 17,
					Component.translatable("shop.digtothecenter.tab." + t.name().toLowerCase(Locale.ROOT)), () -> {
						tab = t;
						rebuildWidgets();
					});
			button.centered = true;
			tabs.add(button);
		}
		if (tab == Tab.SELL) {
			sell = button(left + 70, top + 160, 200, 28, Component.empty(), () -> send("sell", 0));
			sell.centered = true;
			sell.accent = Ui.GREEN;
		} else if (tab == Tab.UPGRADES) {
			for (Upgrade u : Upgrade.values()) {
				rows.add(button(left + 8, top + 53 + 29 * u.ordinal(), W - 16, 28,
						Component.empty(), () -> send("upgrade", u.ordinal())));
			}
		} else {
			for (ToolTier t : ToolTier.values()) {
				rows.add(button(left + 8, top + 53 + 21 * t.ordinal(), W - 16, 20,
						Component.translatable("item.digtothecenter." + t.id()), () -> send("tool", 0)));
			}
		}
		button(left + 8, top + 202, 120, 19, Component.translatable("shop.digtothecenter.refresh"),
				() -> send("refresh", 0)).centered = true;
		button(left + W - 128, top + 202, 120, 19, Component.translatable("shop.digtothecenter.descend"), () -> {
			send("descend", 0);
			onClose();
		}).centered = true;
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

	private long balance() {
		return minecraft.player.getAttachedOrElse(ModData.VIEW, HudView.EMPTY).balance();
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
		long balance = balance();
		for (int i = 0; i < tabs.size(); i++) {
			tabs.get(i).active = i != tab.ordinal();
		}
		if (sell != null) {
			sell.setMessage(Component.translatable("shop.digtothecenter.sell",
					Format.money(Economy.sellPrice(data, data.bagValue()))));
			sell.active = data.bagCount() > 0;
		}
		if (tab == Tab.UPGRADES) {
			for (Upgrade u : Upgrade.values()) {
				updateUpgrade(rows.get(u.ordinal()), u, data, balance);
			}
		} else if (tab == Tab.TOOLS) {
			for (ToolTier t : ToolTier.values()) {
				UiButton row = rows.get(t.ordinal());
				row.icon = new ItemStack(ModContent.TOOLS.get(t));
				row.subtitle = Component.translatable("tool.digtothecenter." + t.id());
				boolean owned = t.ordinal() <= data.tool();
				boolean next = t.ordinal() == data.tool() + 1;
				row.right = owned ? Component.literal("✔") : Component.literal(Format.money(t.price()) + " $");
				row.rightColor = owned || next && balance >= t.price() ? Ui.GREEN : next ? 0xFFFF7070 : Ui.GRAY;
				row.active = next && balance >= t.price();
			}
		}
	}

	private static String effect(Upgrade u, PlayerData data) {
		return switch (u) {
			case POWER -> "+" + Math.round(data.powerBonus() * 100) + "%";
			case BACKPACK -> Long.toString(data.capacity());
			case INCOME -> String.format(Locale.ROOT, "x%.2f", data.multiplier());
			case SPEED -> "+" + Math.round(data.speedBonus() * 100) + "%";
			case LUCK -> Math.round(data.luckChance() * 100) + "%";
		};
	}

	private void updateUpgrade(UiButton row, Upgrade u, PlayerData data, long balance) {
		int level = data.upgrade(u);
		ItemStack icon = new ItemStack(switch (u) {
			case POWER -> Items.BLAZE_POWDER;
			case BACKPACK -> Items.CHEST;
			case INCOME -> Items.GOLD_INGOT;
			case SPEED -> Items.FEATHER;
			case LUCK -> Items.RABBIT_FOOT;
		});
		row.icon = icon;
		row.setMessage(Component.translatable("shop.digtothecenter.upgrade_name",
				Component.translatable("upgrade.digtothecenter." + u.id()), level, u.maxLevel()));
		row.progress = (double) level / u.maxLevel();
		String now = effect(u, data);
		boolean maxed = level >= u.maxLevel();
		row.subtitle = Component.translatable("upgrade.digtothecenter." + u.id() + ".desc",
				maxed ? now : now + " → " + effect(u, data.levelUp(u)));
		if (maxed) {
			row.right = Component.literal("MAX");
			row.rightColor = Ui.GOLD;
			row.active = false;
		} else if (!Economy.unlocked(data, u)) {
			row.right = Component.translatable("shop.digtothecenter.locked",
					Component.translatable("upgrade.digtothecenter." + u.requires().id()), u.requiredLevel());
			row.rightColor = 0xFFFF7070;
			row.active = false;
		} else {
			row.right = Component.literal(Format.money(u.price(level)) + " $");
			row.active = balance >= u.price(level);
			row.rightColor = row.active ? Ui.GREEN : 0xFFFF7070;
		}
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
		String money = Format.money(balance()) + " $";
		int chip = font.width(money) + 14;
		g.fill(left + W - 8 - chip, top + 6, left + W - 8, top + 20, 0xFF12351C);
		Ui.frame(g, left + W - 8 - chip, top + 6, chip, 14, Ui.GREEN);
		g.drawString(font, money, left + W - 1 - chip, top + 9, Ui.GREEN, true);

		if (tab == Tab.SELL) {
			PlayerData data = data();
			g.renderItem(new ItemStack(Items.CHEST), left + W / 2 - 8, top + 60);
			g.drawCenteredString(font, Component.translatable("hud.digtothecenter.bag", data.bagCount(), data.capacity()),
					left + W / 2, top + 82, Ui.WHITE);
			Ui.bar(g, left + 40, top + 95, W - 80, 10, (double) data.bagCount() / data.capacity(),
					data.bagCount() >= data.capacity() ? 0xFFFF5050 : 0xFF4FA8FF);
			g.drawCenteredString(font, Component.translatable("shop.digtothecenter.raw", Format.money(data.bagValue())),
					left + W / 2, top + 114, Ui.GRAY);
			g.drawCenteredString(font, Component.translatable("shop.digtothecenter.multiplier",
					String.format(Locale.ROOT, "%.2f", data.multiplier())), left + W / 2, top + 126, 0xFFC78BFF);
			g.drawCenteredString(font, Component.translatable("shop.digtothecenter.total",
					Format.money(Economy.sellPrice(data, data.bagValue()))), left + W / 2, top + 142, Ui.GREEN);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
