package dev.digtothecenter.content;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import dev.digtothecenter.core.Layer;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.data.ModData;

/** Блок шахты. layer == null у барьера, ядра, пилонов и находок. */
public class MineBlock extends Block {
	private final Layer layer;
	private final boolean ore;
	private final int requiredTier;

	public MineBlock(Layer layer, boolean ore, int requiredTier, BlockBehaviour.Properties properties) {
		super(properties);
		this.layer = layer;
		this.ore = ore;
		this.requiredTier = requiredTier;
	}

	public Layer layer() {
		return layer;
	}

	/** requiredTier < 0 означает «как у слоя на этой высоте» (находки). */
	public int requiredTier(BlockPos pos) {
		return requiredTier >= 0 ? requiredTier : Layer.atRow(Shaft.rowOf(pos.getY())).requiredTier();
	}

	/** Тир, которым игрок копает прямо сейчас: рука и чужие предметы — нулевой. */
	public static int heldTier(Player player) {
		if (!(player.getMainHandItem().getItem() instanceof MineToolItem tool)) {
			return 0;
		}
		// Гаджетом по левой кнопке не копают вообще.
		return tool.tier().digs() ? Math.min(tool.tier().ordinal(), ModData.get(player).tool()) : -1;
	}

	@Override
	protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
		if (!player.isCreative() && heldTier(player) < requiredTier(pos)) {
			return 0.0F;
		}
		return super.getDestroyProgress(state, player, level, pos);
	}

	public boolean ore() {
		return ore;
	}
}
