package dev.digtothecenter.content;

import net.minecraft.world.level.block.state.BlockBehaviour;

import dev.digtothecenter.core.Find;

/** Сундук, кристалл, реликвия или ловушка в породе. */
public class FindBlock extends MineBlock {
	private final Find find;

	public FindBlock(Find find, BlockBehaviour.Properties properties) {
		super(null, false, -1, properties);
		this.find = find;
	}

	public Find find() {
		return find;
	}
}
