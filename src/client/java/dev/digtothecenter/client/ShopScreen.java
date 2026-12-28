package dev.digtothecenter.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import dev.digtothecenter.core.Economy;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.ToolTier;
import dev.digtothecenter.core.Upgrade;
import dev.digtothecenter.data.HudView;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.net.Payloads;

public class ShopScreen extends Screen {
	private final List<Button> upgradeButtons = new ArrayList<>();
	private Button sellButton;
	private Button toolButton;
	private Component notice = Component.empty();

	public ShopScreen() {
		super(Component.translatable("shop.digtothecenter.title"));
	}

	void showNotice(Component text) {
		notice = text;
	}

	@Override
	protected void init() {
		upgradeButtons.clear();
		int left = width / 2 - 155;
		int right = width / 2 + 5;
		sellButton = add(Component.empty(), left, 50, 310, "sell", 0);
		for (Upgrade u : Upgrade.values()) {
			upgradeButtons.add(add(Component.empty(), left, 76 + 22 * u.ordinal(), 150, "upgrade", u.ordinal()));
		}
		toolButton = add(Component.empty(), right, 76, 150, "tool", 0);
		int i = 0;
		for (int percent : new int[] {10, 50, 100}) {
			add(Component.translatable("shop.digtothecenter.bet", percent), right + 51 * i++, 120, 48, "wheel", percent);
		}
		add(Component.translatable("shop.digtothecenter.descend"), right, 164, 150, "descend", 0);
		refresh();
	}

	private Button add(Component label, int x, int y, int w, String action, int arg) {
		return addRenderableWidget(Button.builder(label, b -> ClientPlayNetworking.send(new Payloads.Action(action, arg)))
				.bounds(x, y, w, 20).build());
	}

	@Override
	public void tick() {
		refresh();
	}

	private void refresh() {
		if (minecraft.player == null || sellButton == null) {
			return;
		}
		PlayerData data = ModData.get(minecraft.player);
		long balance = minecraft.player.getAttachedOrElse(ModData.VIEW, HudView.EMPTY).balance();

		sellButton.setMessage(Component.translatable("shop.digtothecenter.sell", data.bagCount(),
				Economy.sellPrice(data, data.bagValue())));
		sellButton.active = data.bagCount() > 0;

		for (Upgrade u : Upgrade.values()) {
			Button button = upgradeButtons.get(u.ordinal());
			int level = data.upgrade(u);
			Component name = Component.translatable("upgrade.digtothecenter." + u.id());
			if (level >= u.maxLevel()) {
				button.setMessage(Component.translatable("shop.digtothecenter.maxed", name));
				button.active = false;
			} else if (!Economy.unlocked(data, u)) {
				button.setMessage(Component.translatable("shop.digtothecenter.locked", name,
						Component.translatable("upgrade.digtothecenter." + u.requires().id()), u.requiredLevel()));
				button.active = false;
			} else {
				button.setMessage(Component.translatable("shop.digtothecenter.upgrade", name, level, u.price(level)));
				button.active = balance >= u.price(level);
			}
		}

		int next = data.tool() + 1;
		if (next >= ToolTier.values().length) {
			toolButton.setMessage(Component.translatable("shop.digtothecenter.all_tools"));
			toolButton.active = false;
		} else {
			ToolTier tier = ToolTier.byIndex(next);
			toolButton.setMessage(Component.translatable("shop.digtothecenter.tool",
					Component.translatable("item.digtothecenter." + tier.id()), tier.price()));
			toolButton.active = balance >= tier.price();
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		long balance = minecraft.player == null ? 0
				: minecraft.player.getAttachedOrElse(ModData.VIEW, HudView.EMPTY).balance();
		graphics.drawCenteredString(font, title, width / 2, 16, 0xFFFFD447);
		graphics.drawCenteredString(font, Component.translatable("hud.digtothecenter.money", balance), width / 2, 32, 0xFF80FF80);
		graphics.drawString(font, Component.translatable("shop.digtothecenter.wheel"), width / 2 + 5, 106, 0xFFFFFFFF, true);
		graphics.drawString(font, Component.translatable("shop.digtothecenter.odds"), width / 2 + 5, 146, 0xFFA0A0A0, true);
		graphics.drawCenteredString(font, notice, width / 2, 194, 0xFFFFFFFF);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
