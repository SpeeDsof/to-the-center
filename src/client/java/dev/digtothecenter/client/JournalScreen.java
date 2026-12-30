package dev.digtothecenter.client;

import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import dev.digtothecenter.core.Artifact;
import dev.digtothecenter.core.Contract;
import dev.digtothecenter.core.Format;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.Skill;
import dev.digtothecenter.data.HudView;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.net.Payloads;

/** Журнал старателя: древо навыков, задания, артефакты и перерождение. */
public class JournalScreen extends Screen {
	private static final int W = 360;
	private static final int H = 236;

	private enum Tab {
		SKILLS, CONTRACTS, ARTIFACTS, REBIRTH
	}

	private static Tab tab = Tab.SKILLS;
	private UiButton action;
	private Skill hovered;
	private int left;
	private int top;

	public JournalScreen() {
		super(Component.translatable("journal.digtothecenter.title"));
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		action = null;
		for (Tab t : Tab.values()) {
			UiButton button = addRenderableWidget(new UiButton(left + 8 + 87 * t.ordinal(), top + 22, 83, 17,
					Component.translatable("journal.digtothecenter.tab." + t.name().toLowerCase(Locale.ROOT)), () -> {
						tab = t;
						rebuildWidgets();
					}));
			button.centered = true;
			button.active = t != tab;
		}
		if (tab == Tab.SKILLS) {
			for (Skill skill : Skill.values()) {
				addRenderableWidget(new Node(skill, nodeX(skill) - 12, nodeY(skill) - 12));
			}
			action = addRenderableWidget(new UiButton(left + W - 90, top + 4, 82, 15,
					Component.translatable("journal.digtothecenter.respec"), () -> send("respec", 0)));
		} else if (tab == Tab.REBIRTH) {
			action = addRenderableWidget(new UiButton(left + 80, top + 176, 200, 28,
					Component.translatable("journal.digtothecenter.rebirth"), () -> {
						send("prestige", 0);
						onClose();
					}));
			action.accent = 0xFFC78BFF;
		}
		if (action != null) {
			action.centered = true;
		}
		tick();
	}

	private int nodeX(Skill skill) {
		return left + 62 + 118 * skill.branch + 30 * skill.column;
	}

	private int nodeY(Skill skill) {
		return top + 70 + 36 * skill.row;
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
		if (minecraft.player == null || action == null) {
			return;
		}
		boolean surface = minecraft.player.getY() >= Shaft.SURFACE_Y;
		action.active = tab == Tab.REBIRTH ? surface && view().completed() : surface && data().skills() != 0;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.renderBackground(g, mouseX, mouseY, delta);
		Ui.panel(g, left, top, W, H, 0xFFC78BFF);
		g.drawString(font, title, left + 10, top + 8, 0xFFC78BFF, true);
		if (minecraft.player == null) {
			return;
		}
		PlayerData data = data();
		switch (tab) {
			case SKILLS -> skills(g, data, mouseX, mouseY);
			case CONTRACTS -> contracts(g, data);
			case ARTIFACTS -> artifacts(g, data, mouseX, mouseY);
			case REBIRTH -> rebirth(g, data);
		}
	}

	private void skills(GuiGraphics g, PlayerData data, int mouseX, int mouseY) {
		g.drawString(font, Component.translatable("journal.digtothecenter.points", data.skillPoints()), left + 130, top + 8, Ui.GOLD, true);
		for (int b = 0; b < 3; b++) {
			g.drawCenteredString(font, Component.translatable("journal.digtothecenter.branch" + b), left + 62 + 118 * b, top + 43, Ui.WHITE);
		}
		// Связи между узлами.
		for (Skill skill : Skill.values()) {
			for (Skill parent : skill.parents()) {
				int color = data.has(skill) && data.has(parent) ? Ui.GOLD : data.has(parent) ? 0xFF8088C0 : 0xFF3A3E5C;
				int mid = nodeY(parent) + 18;
				g.fill(nodeX(parent) - 1, nodeY(parent), nodeX(parent) + 1, mid + 1, color);
				g.fill(Math.min(nodeX(parent), nodeX(skill)) - 1, mid - 1, Math.max(nodeX(parent), nodeX(skill)) + 1, mid + 1, color);
				g.fill(nodeX(skill) - 1, mid - 1, nodeX(skill) + 1, nodeY(skill), color);
			}
		}
		hovered = null;
		for (Skill skill : Skill.values()) {
			if (Math.abs(mouseX - nodeX(skill)) <= 12 && Math.abs(mouseY - nodeY(skill)) <= 12) {
				hovered = skill;
			}
		}
		if (hovered == null) {
			g.drawCenteredString(font, Component.translatable("journal.digtothecenter.skill_hint"), left + W / 2, top + 213, Ui.GRAY);
		} else {
			g.drawCenteredString(font, Component.translatable("journal.digtothecenter.skill_title",
					Component.translatable("skill.digtothecenter." + hovered.id()), hovered.cost), left + W / 2, top + 208, Ui.GOLD);
			g.drawCenteredString(font, Component.translatable("skill.digtothecenter." + hovered.id() + ".desc"),
					left + W / 2, top + 220, Ui.WHITE);
		}
	}

	private void contracts(GuiGraphics g, PlayerData data) {
		List<Contract> list = data.contracts();
		for (int i = 0; i < list.size(); i++) {
			Contract c = list.get(i);
			int y = top + 48 + 52 * i;
			Ui.panel(g, left + 14, y, W - 28, 46, Ui.GOLD);
			g.drawString(font, Component.translatable("contract.digtothecenter." + c.type().id(), Format.money(c.target())),
					left + 24, y + 8, Ui.WHITE, true);
			String reward = "+" + Format.money(c.reward()) + " $  ✦1";
			g.drawString(font, reward, left + W - 24 - font.width(reward), y + 8, Ui.GREEN, true);
			Ui.bar(g, left + 24, y + 25, W - 48, 8, (double) c.progress() / c.target(), 0xFF4FA8FF);
			g.drawCenteredString(font, Format.money(c.progress()) + " / " + Format.money(c.target()), left + W / 2, y + 35, Ui.GRAY);
		}
		g.drawCenteredString(font, Component.translatable("journal.digtothecenter.contracts_done", data.contractsDone()),
				left + W / 2, top + 212, Ui.GRAY);
	}

	private void artifacts(GuiGraphics g, PlayerData data, int mouseX, int mouseY) {
		Artifact hover = null;
		int found = 0;
		for (Artifact artifact : Artifact.values()) {
			int i = artifact.ordinal();
			int x = left + 42 + 72 * (i % 4);
			int y = top + 48 + 50 * (i / 4);
			boolean has = data.has(artifact);
			found += has ? 1 : 0;
			boolean over = mouseX >= x && mouseX < x + 60 && mouseY >= y && mouseY < y + 44;
			hover = over ? artifact : hover;
			g.fill(x, y, x + 60, y + 44, has ? 0xFF2C3050 : 0xFF171928);
			Ui.frame(g, x, y, 60, 44, has ? artifact.rarity.color : over ? 0xFF8088C0 : 0xFF3A3E5C);
			g.pose().pushMatrix();
			int bob = has ? (int) Math.round(Math.sin(Util.getMillis() / 300.0 + i) * 2) : 0;
			g.pose().translate(x + 14, y + 6 + bob);
			g.pose().scale(2.0F, 2.0F);
			g.renderItem(new ItemStack(has ? icon(artifact) : Items.GRAY_DYE), 0, 0);
			g.pose().popMatrix();
		}
		if (hover == null) {
			g.drawCenteredString(font, Component.translatable("journal.digtothecenter.collected", found, Artifact.values().length),
					left + W / 2, top + 212, Ui.GRAY);
			return;
		}
		Component rarity = Component.translatable("rarity.digtothecenter." + hover.rarity.id());
		g.drawCenteredString(font, data.has(hover)
				? Component.translatable("journal.digtothecenter.artifact_title", Component.translatable("artifact.digtothecenter." + hover.id()), rarity)
				: Component.translatable("journal.digtothecenter.unknown", rarity), left + W / 2, top + 206, hover.rarity.color);
		g.drawCenteredString(font, Component.translatable("artifact.digtothecenter." + hover.id() + ".desc"),
				left + W / 2, top + 219, Ui.WHITE);
	}

	private static Item icon(Artifact artifact) {
		return switch (artifact) {
			case FOSSIL -> Items.BONE;
			case OLD_LANTERN -> Items.LANTERN;
			case RUSTY_GEAR -> Items.IRON_NUGGET;
			case LUCKY_COIN -> Items.GOLD_NUGGET;
			case LEATHER_SACK -> Items.BUNDLE;
			case MINER_HELMET -> Items.IRON_HELMET;
			case AMBER -> Items.HONEYCOMB;
			case CLOCKWORK -> Items.CLOCK;
			case DRAGON_SCALE -> Items.DRAGON_BREATH;
			case METEORITE -> Items.MAGMA_CREAM;
			case GOLDEN_IDOL -> Items.GOLD_BLOCK;
			case EARTH_HEART -> Items.NETHER_STAR;
		};
	}

	private static Item icon(Skill skill) {
		return switch (skill) {
			case GRIP -> Items.IRON_PICKAXE;
			case SPARK -> Items.FIREWORK_STAR;
			case COOLDOWN -> Items.CLOCK;
			case ORE_HUNTER -> Items.DIAMOND;
			case BLAST -> Items.TNT;
			case AFTERSHOCK -> Items.NETHERITE_PICKAXE;
			case BARGAIN -> Items.EMERALD;
			case POCKETS -> Items.BUNDLE;
			case COMBO_MASTER -> Items.BLAZE_POWDER;
			case AUTO_SELL -> Items.HOPPER;
			case LUCKY_WHEEL -> Items.RABBIT_FOOT;
			case TYCOON -> Items.GOLD_BLOCK;
			case LIGHT_FEET -> Items.LEATHER_BOOTS;
			case SENSE -> Items.SPYGLASS;
			case HEATPROOF -> Items.MAGMA_CREAM;
			case ARCHAEOLOGIST -> Items.BRUSH;
			case IRONSKIN -> Items.IRON_CHESTPLATE;
			case CORE_BREAKER -> Items.NETHERITE_SWORD;
		};
	}

	private void rebirth(GuiGraphics g, PlayerData data) {
		g.pose().pushMatrix();
		g.pose().translate(left + W / 2.0F, top + 56);
		g.pose().scale(2.0F, 2.0F);
		g.drawCenteredString(font, Component.translatable("journal.digtothecenter.prestige", data.prestige()), 0, 0, 0xFFC78BFF);
		g.pose().popMatrix();
		for (int i = 0; i < 5; i++) {
			g.drawCenteredString(font, Component.translatable("journal.digtothecenter.rebirth_line" + i),
					left + W / 2, top + 90 + 14 * i, i == 0 ? Ui.WHITE : Ui.GRAY);
		}
		if (!view().completed()) {
			g.drawCenteredString(font, Component.translatable("journal.digtothecenter.need_core"), left + W / 2, top + 214, 0xFFFF7070);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Круглый узел древа. */
	private class Node extends AbstractWidget {
		private final Skill skill;

		Node(Skill skill, int x, int y) {
			super(x, y, 24, 24, Component.translatable("skill.digtothecenter." + skill.id()));
			this.skill = skill;
		}

		@Override
		public void onClick(MouseButtonEvent event, boolean doubleClick) {
			send("skill", skill.ordinal());
		}

		@Override
		protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
			PlayerData data = data();
			boolean has = data.has(skill);
			boolean can = data.canLearn(skill);
			int x = getX();
			int y = getY();
			g.fill(x, y, x + 24, y + 24, has ? 0xFF6B5A1E : can ? 0xFF35407A : 0xFF1C1F36);
			int border = has ? Ui.GOLD : can ? (Util.getMillis() / 400 % 2 == 0 ? Ui.GREEN : 0xFF3E8A48) : 0xFF3A3E5C;
			Ui.frame(g, x, y, 24, 24, isHovered() ? Ui.WHITE : border);
			g.renderItem(new ItemStack(icon(skill)), x + 4, y + 4);
			if (!has && !can) {
				g.fill(x + 1, y + 1, x + 23, y + 23, 0x80101120);
			}
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			defaultButtonNarrationText(output);
		}
	}
}
