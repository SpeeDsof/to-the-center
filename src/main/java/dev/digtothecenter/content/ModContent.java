package dev.digtothecenter.content;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.core.Ore;
import dev.digtothecenter.core.Tool;
import dev.digtothecenter.core.Zone;

public final class ModContent {
	private static final List<Item> ALL_ITEMS = new ArrayList<>();
	public static final Map<Zone, Block> ROCKS = new EnumMap<>(Zone.class);
	public static final Map<Zone.Hazard, Block> HAZARDS = new EnumMap<>(Zone.Hazard.class);
	public static final Map<Ore, Block> ORES = new EnumMap<>(Ore.class);
	public static final Map<Tool, Item> TOOLS = new EnumMap<>(Tool.class);
	public static Block SHARD;
	public static Block RELIC;
	public static Block CHEST;
	public static Block TNT;
	public static Block GLOW;
	public static Block SEAL;
	public static Block ALTAR;
	public static Block CORE;
	public static Block PYLON;
	public static Block WHEEL;
	public static Block SHOPKEEPER;
	public static Block COUNTER;
	public static Block VAULT;
	public static Block FORGE_PEDESTAL;
	public static Block RUNE_PEDESTAL;

	private ModContent() {
	}

	public static void initialize() {
		for (Tool tool : Tool.values()) {
			TOOLS.put(tool, item(tool.id, props -> new DrillItem(tool, props.stacksTo(1))));
		}
		for (Zone zone : Zone.values()) {
			SoundType sound = zone == Zone.SOIL ? SoundType.GRAVEL : SoundType.STONE;
			ROCKS.put(zone, mine("rock_" + zone.id, MineBlock.Kind.ROCK, zone, null, zone.hardness, sound, 0));
			if (zone.hazard != Zone.Hazard.NONE) {
				HAZARDS.put(zone.hazard, mine(zone.hazard.id(), MineBlock.Kind.HAZARD, zone, null, zone.hardness, sound,
						zone.hazard == Zone.Hazard.LOOSE_ROCK ? 0 : 7));
			}
		}
		for (Ore ore : Ore.values()) {
			ORES.put(ore, mine(ore.id + "_ore", MineBlock.Kind.ORE, ore.zone(), ore, ore.zone().hardness * 1.2F, SoundType.STONE, 7));
		}
		SHARD = mine("seal_shard", MineBlock.Kind.SHARD, null, null, 1.5F, SoundType.AMETHYST, 13);
		RELIC = mine("reliquary", MineBlock.Kind.RELIC, null, null, 1.5F, SoundType.AMETHYST, 12);
		CHEST = mine("supply_chest", MineBlock.Kind.CHEST, null, null, 1.0F, SoundType.WOOD, 9);
		TNT = mine("old_tnt", MineBlock.Kind.TNT, null, null, 0.8F, SoundType.WOOD, 4);
		GLOW = mine("glow_crystal", MineBlock.Kind.ROCK, Zone.SOIL, null, 1.0F, SoundType.AMETHYST, 15);
		CORE = mine("earth_core", MineBlock.Kind.CORE, null, null, 1.0F, SoundType.AMETHYST, 15);
		PYLON = mine("shield_pylon", MineBlock.Kind.PYLON, null, null, 2.0F, SoundType.AMETHYST, 12);

		SEAL = register("seal_rock", key -> new Block(unbreakable(key).sound(SoundType.DEEPSLATE).lightLevel(s -> 4)));
		ALTAR = register("seal_altar", key -> new AltarBlock(unbreakable(key).sound(SoundType.STONE).lightLevel(s -> 14)));
		WHEEL = register("fortune_wheel", key -> new WheelBlock(unbreakable(key).sound(SoundType.WOOD).lightLevel(s -> 12).noOcclusion()));
		SHOPKEEPER = register("shopkeeper", key -> new ShopBlock(unbreakable(key).sound(SoundType.WOOD).lightLevel(s -> 10).noOcclusion()));
		COUNTER = register("shop_counter", key -> new ShopBlock(unbreakable(key).sound(SoundType.WOOD).lightLevel(s -> 10).noOcclusion()));

		VAULT = mine("vault_brick", MineBlock.Kind.VAULT, null, null, 2.5F, SoundType.DEEPSLATE_BRICKS, 6);
		FORGE_PEDESTAL = register("forge_pedestal",
				key -> new SiteBlock(unbreakable(key).sound(SoundType.ANVIL).lightLevel(s -> 15)));
		RUNE_PEDESTAL = register("rune_pedestal",
				key -> new SiteBlock(unbreakable(key).sound(SoundType.AMETHYST).lightLevel(s -> 15)));

		ResourceKey<CreativeModeTab> tab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, DigToTheCenter.id("main"));
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, tab, FabricItemGroup.builder()
				.icon(() -> new ItemStack(TOOLS.get(Tool.PLASMA_DRILL)))
				.title(Component.translatable("itemGroup.digtothecenter"))
				.displayItems((params, output) -> ALL_ITEMS.forEach(output::accept))
				.build());
	}

	private static BlockBehaviour.Properties unbreakable(ResourceKey<Block> key) {
		return BlockBehaviour.Properties.of().setId(key).strength(-1.0F, 3_600_000.0F);
	}

	private static Block mine(String name, MineBlock.Kind kind, Zone zone, Ore ore, float hardness, SoundType sound, int light) {
		return register(name, key -> new MineBlock(kind, zone, ore,
				BlockBehaviour.Properties.of().setId(key).strength(hardness, 1200.0F).sound(sound).lightLevel(s -> light)));
	}

	private static Block register(String name, Function<ResourceKey<Block>, Block> factory) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, DigToTheCenter.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(key));
		item(name, props -> new BlockItem(block, props.useBlockDescriptionPrefix()));
		return block;
	}

	private static Item item(String name, Function<Item.Properties, Item> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, DigToTheCenter.id(name));
		Item item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
		ALL_ITEMS.add(item);
		return item;
	}
}
