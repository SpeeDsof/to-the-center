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
import dev.digtothecenter.core.Find;
import dev.digtothecenter.core.Layer;
import dev.digtothecenter.core.ToolTier;

public final class ModContent {
	private static final List<Item> ALL_ITEMS = new ArrayList<>();
	public static final Map<Layer, Block> BLOCKS = new EnumMap<>(Layer.class);
	public static final Map<Layer, Block> ORES = new EnumMap<>(Layer.class);
	public static final Map<ToolTier, Item> TOOLS = new EnumMap<>(ToolTier.class);
	public static Block BARRIER;
	public static Block CORE;
	public static Block WHEEL;
	public static Block SHOPKEEPER;
	public static Block COUNTER;
	public static Block PYLON;
	public static final Map<Find, Block> FINDS = new EnumMap<>(Find.class);

	private ModContent() {
	}

	public static void initialize() {
		for (ToolTier tier : ToolTier.values()) {
			TOOLS.put(tier, item(tier.id(), props -> new MineToolItem(tier, props.stacksTo(1))));
		}
		for (Layer layer : Layer.values()) {
			SoundType sound = layer.ordinal() < 2 ? SoundType.GRAVEL : SoundType.STONE;
			BLOCKS.put(layer, block(layer.id(), layer, false, layer.hardness(), sound, 0));
			ORES.put(layer, block(layer.id() + "_ore", layer, true, layer.hardness(), sound, 7));
		}
		BARRIER = block("reinforced_bedrock", null, false, 25.0F, SoundType.DEEPSLATE, 3);
		CORE = block("earth_core", null, false, 1.0F, SoundType.AMETHYST, 15);
		PYLON = block("shield_pylon", null, false, 4.0F, SoundType.AMETHYST, 12);
		for (Find find : Find.values()) {
			FINDS.put(find, find(find));
		}

		WHEEL = wheel();
		SHOPKEEPER = shopBlock("shopkeeper");
		COUNTER = shopBlock("shop_counter");

		ResourceKey<CreativeModeTab> key = ResourceKey.create(Registries.CREATIVE_MODE_TAB, DigToTheCenter.id("main"));
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, key, FabricItemGroup.builder()
				.icon(() -> new ItemStack(TOOLS.get(ToolTier.PLASMA_CUTTER)))
				.title(Component.translatable("itemGroup.digtothecenter"))
				.displayItems((params, output) -> ALL_ITEMS.forEach(output::accept))
				.build());
	}

	private static Block find(Find find) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, DigToTheCenter.id(find.id));
		SoundType sound = find == Find.CHEST ? SoundType.WOOD : SoundType.AMETHYST;
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, new FindBlock(find,
				BlockBehaviour.Properties.of().setId(key).strength(2.0F, 1200.0F).sound(sound).lightLevel(state -> 9)));
		item(find.id, props -> new BlockItem(block, props.useBlockDescriptionPrefix()));
		return block;
	}

	private static Block wheel() {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, DigToTheCenter.id("fortune_wheel"));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, new WheelBlock(BlockBehaviour.Properties.of()
				.setId(key).strength(-1.0F, 3_600_000.0F).sound(SoundType.WOOD).lightLevel(state -> 12).noOcclusion()));
		item("fortune_wheel", props -> new BlockItem(block, props.useBlockDescriptionPrefix()));
		return block;
	}

	private static Block shopBlock(String name) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, DigToTheCenter.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, new ShopBlock(BlockBehaviour.Properties.of()
				.setId(key).strength(-1.0F, 3_600_000.0F).sound(SoundType.WOOD).lightLevel(state -> 10).noOcclusion()));
		item(name, props -> new BlockItem(block, props.useBlockDescriptionPrefix()));
		return block;
	}

	private static Item item(String name, Function<Item.Properties, Item> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, DigToTheCenter.id(name));
		Item item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
		ALL_ITEMS.add(item);
		return item;
	}

	private static Block block(String name, Layer layer, boolean ore, float hardness, SoundType sound, int light) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, DigToTheCenter.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, new MineBlock(layer, ore,
				layer != null ? layer.requiredTier() : name.equals("reinforced_bedrock") ? Layer.BARRIER_TIER : Layer.CORE_TIER,
				BlockBehaviour.Properties.of().setId(key).strength(hardness, 1200.0F).sound(sound).lightLevel(state -> light)));
		item(name, props -> new BlockItem(block, props.useBlockDescriptionPrefix()));
		return block;
	}
}
