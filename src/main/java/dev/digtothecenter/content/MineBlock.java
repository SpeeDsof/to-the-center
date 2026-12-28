package dev.digtothecenter.content;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

import dev.digtothecenter.core.Layer;

/** Блок шахты. layer == null у барьера и ядра. */
public class MineBlock extends Block {
	private final Layer layer;
	private final boolean ore;

	public MineBlock(Layer layer, boolean ore, BlockBehaviour.Properties properties) {
		super(properties);
		this.layer = layer;
		this.ore = ore;
	}

	public Layer layer() {
		return layer;
	}

	public boolean ore() {
		return ore;
	}
}
