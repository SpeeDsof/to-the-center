package dev.digtothecenter.content;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import dev.digtothecenter.core.ToolTier;
import dev.digtothecenter.game.MineActions;

public class MineToolItem extends Item {
	private final ToolTier tier;

	public MineToolItem(ToolTier tier, Item.Properties properties) {
		super(properties);
		this.tier = tier;
	}

	public ToolTier tier() {
		return tier;
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		return state.getBlock() instanceof MineBlock ? (tier.digs() ? tier.speed() : 0.0F) : 1.0F;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (tier.cooldownTicks() == 0) {
			return InteractionResult.PASS;
		}
		ItemStack stack = player.getItemInHand(hand);
		if (player instanceof ServerPlayer serverPlayer && !player.getCooldowns().isOnCooldown(stack)) {
			int cooldown = MineActions.useAbility(serverPlayer, tier);
			if (cooldown > 0) {
				player.getCooldowns().addCooldown(stack, cooldown);
			}
		}
		return InteractionResult.SUCCESS;
	}
}
