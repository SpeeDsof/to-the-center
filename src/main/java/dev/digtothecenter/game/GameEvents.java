package dev.digtothecenter.game;

import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.content.MineBlock;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.ToolTier;
import dev.digtothecenter.data.HudView;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.data.TeamData;
import dev.digtothecenter.net.Payloads;

public final class GameEvents {
	private static final String SHOP_TAG = "dttc_shop";
	private static int ticks;

	private GameEvents() {
	}

	public static void register() {
		// Защита площадки, допуск по инструменту и переполненный рюкзак.
		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
			if (world.dimension() != DigToTheCenter.MINE || player.isCreative()) {
				return true;
			}
			if (!(state.getBlock() instanceof MineBlock block) || MineBlock.heldTier(player) < block.requiredTier()) {
				return false;
			}
			PlayerData data = ModData.get(player);
			if (block.layer() != null && data.bagCount() >= data.capacity()) {
				player.displayClientMessage(Component.translatable("message.digtothecenter.bag_full"), true);
				return false;
			}
			return true;
		});

		AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
			if (world.isClientSide() && !player.isCreative() && world.getBlockState(pos).getBlock() instanceof MineBlock block
					&& MineBlock.heldTier(player) < block.requiredTier()) {
				player.displayClientMessage(Component.translatable("message.digtothecenter.need_tool",
						Component.translatable("item.digtothecenter." + ToolTier.byIndex(block.requiredTier()).id())), true);
			}
			return InteractionResult.PASS;
		});

		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
			if (player instanceof ServerPlayer serverPlayer) {
				MineActions.onBreak(serverPlayer, pos, state);
			}
		});

		UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			if (world.dimension() != DigToTheCenter.MINE || !entity.getTags().contains(SHOP_TAG)) {
				return InteractionResult.PASS;
			}
			if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer serverPlayer) {
				ServerPlayNetworking.send(serverPlayer, new Payloads.OpenShop());
			}
			return InteractionResult.SUCCESS;
		});

		// После больших взрывов игрок падает далеко вниз: в шахте урона от падения нет.
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(entity instanceof ServerPlayer
				&& entity.level().dimension() == DigToTheCenter.MINE && source.is(DamageTypeTags.IS_FALL)));

		ServerTickEvents.END_SERVER_TICK.register(GameEvents::tick);
	}

	private static void tick(MinecraftServer server) {
		ShaftGenerator.tick(server);
		Bonuses.tick(server);
		if (++ticks % 10 != 0) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			boolean inMine = Travel.inMine(player);
			PlayerData data = ModData.get(player);
			modifier(player, Attributes.BLOCK_BREAK_SPEED, "power", inMine ? data.powerBonus() : 0);
			modifier(player, Attributes.MOVEMENT_SPEED, "speed", inMine ? data.speedBonus() : 0);
			if (inMine && !player.isCreative() && !player.isSpectator()) {
				TeamData team = ModData.team(server);
				int depth = Math.min(Shaft.depthOf(player.getY()), Shaft.FLOOR_ROW);
				if (depth > team.deepest()) {
					ModData.setTeam(server, team.withDeepest(depth));
				}
			}
			if (inMine) {
				player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, true, false, false));
			}
			HudView view = new HudView(ModData.balance(player), ModData.team(server).deepest(),
					Bonuses.combo(player), Bonuses.rushSeconds());
			if (!view.equals(player.getAttached(ModData.VIEW))) {
				player.setAttached(ModData.VIEW, view);
			}
		}
		if (ticks % 100 == 0) {
			keepShopkeeper(server);
		}
	}

	private static void modifier(ServerPlayer player, Holder<Attribute> attribute, String name, double amount) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		if (amount > 0) {
			instance.addOrUpdateTransientModifier(new AttributeModifier(DigToTheCenter.id(name), amount,
					AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		} else {
			instance.removeModifier(DigToTheCenter.id(name));
		}
	}

	/** Следит, чтобы на площадке был ровно один приёмщик, пока рядом есть игроки. */
	private static void keepShopkeeper(MinecraftServer server) {
		ServerLevel mine = server.getLevel(DigToTheCenter.MINE);
		if (mine == null || ModData.team(server).nextRow() < 0
				|| mine.players().stream().noneMatch(Travel::atShop)) {
			return;
		}
		Decor.ensure(mine);
		int y = Shaft.SURFACE_Y + 1;
		List<Entity> found = mine.getEntities((Entity) null, new AABB(-12, y - 2, -12, 13, y + 4, 13),
				e -> e.getTags().contains(SHOP_TAG));
		if (!found.isEmpty()) {
			found.stream().skip(1).forEach(Entity::discard);
			return;
		}
		var npc = EntityType.VILLAGER.create(mine, EntitySpawnReason.COMMAND);
		if (npc == null) {
			return;
		}
		npc.setPos(4.5, y, 9.5);
		npc.setYRot(180.0F);
		npc.setYHeadRot(180.0F);
		npc.setNoAi(true);
		npc.setInvulnerable(true);
		npc.setSilent(true);
		npc.setPersistenceRequired();
		npc.setCustomName(Component.translatable("entity.digtothecenter.shopkeeper"));
		npc.setCustomNameVisible(true);
		npc.addTag(SHOP_TAG);
		mine.addFreshEntity(npc);
	}
}
