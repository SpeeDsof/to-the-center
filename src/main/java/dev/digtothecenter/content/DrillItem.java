package dev.digtothecenter.content;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import dev.digtothecenter.core.Tool;

public class DrillItem extends Item {
	private final Tool tool;

	public DrillItem(Tool tool, Item.Properties properties) {
		super(properties);
		this.tool = tool;
	}

	public Tool tool() {
		return tool;
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		return state.getBlock() instanceof MineBlock ? tool.speed : 1.0F;
	}
}
