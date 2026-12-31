package dev.digtothecenter.client;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Ability;
import dev.digtothecenter.core.Gear;
import dev.digtothecenter.core.Ore;
import dev.digtothecenter.core.Relic;

/** Значки для окон и HUD. */
final class Icons {
	private Icons() {
	}

	static ItemStack ore(Ore ore) {
		return new ItemStack(ModContent.ORES.get(ore));
	}

	static ItemStack gear(Gear gear) {
		return new ItemStack(switch (gear) {
			case POWER -> Items.BLAZE_POWDER;
			case BACKPACK -> Items.CHEST;
			case GREED -> Items.GOLD_INGOT;
			case BOOTS -> Items.LEATHER_BOOTS;
			case ARMOR -> Items.IRON_CHESTPLATE;
			case SUIT -> Items.MAGMA_CREAM;
		});
	}

	static ItemStack ability(Ability ability) {
		return new ItemStack(switch (ability) {
			case DYNAMITE -> Items.TNT;
			case LASER -> Items.END_CRYSTAL;
			case BLACK_HOLE -> Items.ENDER_EYE;
		});
	}

	static ItemStack relic(Relic relic) {
		Item item = switch (relic) {
			case DRILL_HEART -> Items.HEART_OF_THE_SEA;
			case SATCHEL -> Items.BUNDLE;
			case MERCHANT -> Items.EMERALD;
			case DOUBLE_ORE -> Items.RAW_GOLD;
			case VEIN_MINER -> Items.GLOW_BERRIES;
			case BOMBER -> Items.FIRE_CHARGE;
			case HASTE -> Items.CLOCK;
			case BIG_BOOM -> Items.TNT_MINECART;
			case COURIER -> Items.ENDER_CHEST;
			case SALAMANDER -> Items.BLAZE_ROD;
			case VITALITY -> Items.GOLDEN_APPLE;
			case WARRIOR -> Items.IRON_SWORD;
			case SPRINTER -> Items.RABBIT_FOOT;
			case MIDAS -> Items.GOLD_BLOCK;
			case REGEN -> Items.GHAST_TEAR;
			case SLAYER -> Items.NETHER_STAR;
			case TREASURE -> Items.FILLED_MAP;
			case FRENZY -> Items.BLAZE_POWDER;
		};
		return new ItemStack(item);
	}
}
