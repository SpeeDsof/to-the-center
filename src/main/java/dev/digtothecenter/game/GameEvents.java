package dev.digtothecenter.game;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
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

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.content.MineBlock;
import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Layer;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.ToolTier;
import dev.digtothecenter.data.HudView;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.data.TeamData;

public final class GameEvents {
	private static final String SHOP_TAG = "dttc_shop";
	private static int ticks;
	private static final Map<UUID, Integer> HEAT = new HashMap<>();

	private GameEvents() {
	}

	public static void register() {
		// Защита площадки, допуск по инструменту и переполненный рюкзак.
		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
			if (world.dimension() != DigToTheCenter.MINE || player.isCreative()) {
				return true;
			}
			if (!(state.getBlock() instanceof MineBlock block) || MineBlock.heldTier(player) < block.requiredTier(pos)) {
				return false;
			}
			// Ядро не ломается: каждый «слом» — это удар по нему.
			if (state.is(ModContent.CORE)) {
				if (player instanceof ServerPlayer serverPlayer) {
					Boss.hit(serverPlayer, ToolTier.byIndex(MineBlock.heldTier(player)), false);
				}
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
					&& MineBlock.heldTier(player) < block.requiredTier(pos)) {
				player.displayClientMessage(MineBlock.heldTier(player) < 0
						? Component.translatable("message.digtothecenter.gadget")
						: Component.translatable("message.digtothecenter.need_tool",
								Component.translatable("item.digtothecenter." + ToolTier.byIndex(block.requiredTier(pos)).id())), true);
			}
			return InteractionResult.PASS;
		});

		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
			if (player instanceof ServerPlayer serverPlayer) {
				MineActions.onBreak(serverPlayer, pos, state);
			}
		});

		// После больших взрывов игрок падает далеко вниз: в шахте урона от падения нет.
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(entity instanceof ServerPlayer
				&& entity.level().dimension() == DigToTheCenter.MINE && source.is(DamageTypeTags.IS_FALL)));

		// В шахте не умирают: выбрасывает в лагерь, половина рюкзака теряется.
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			if (!(entity instanceof ServerPlayer player) || !Travel.inMine(player)) {
				return true;
			}
			player.setHealth(player.getMaxHealth());
			player.clearFire();
			player.removeAllEffects();
			PlayerData data = ModData.get(player);
			ModData.set(player, data.emptyBag().store(data.bagCount() / 2, data.bagValue() / 2));
			HEAT.remove(player.getUUID());
			Travel.toSurface(player);
			Progression.toast(player, Component.translatable("event.digtothecenter.rescued"),
					Component.translatable("event.digtothecenter.rescued.desc"), 0xFFFF5050);
			return false;
		});

		ServerTickEvents.END_SERVER_TICK.register(GameEvents::tick);
	}

	private static void tick(MinecraftServer server) {
		ShaftGenerator.tick(server);
		Bonuses.tick(server);
		Effects.tick(server);
		Boss.tick(server);
		if (++ticks % 10 != 0) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			boolean inMine = Travel.inMine(player);
			if (inMine) {
				sync(server, player);
			}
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
			if (ticks % 20 == 0) {
				heat(player, inMine);
				if (inMine) {
					ambience(player);
				}
			}
			TeamData now = ModData.team(server);
			HudView view = new HudView(ModData.balance(player), now.deepest(), Bonuses.combo(player), Bonuses.rushSeconds(),
					HEAT.getOrDefault(player.getUUID(), 0), now.completed());
			if (!view.equals(player.getAttached(ModData.VIEW))) {
				player.setAttached(ModData.VIEW, view);
			}
		}
		if (ticks % 40 == 0) {
			keepShopkeeper(server);
		}
	}

	/** Старые миры перестраиваются, отставшие от перерождения догоняют команду. */
	private static void sync(MinecraftServer server, ServerPlayer player) {
		TeamData team = ModData.team(server);
		if (team.needsBuild()) {
			Travel.toSurface(player);
			return;
		}
		PlayerData data = ModData.get(player);
		if (data.era() < team.era()) {
			boolean newcomer = data.blocksMined() == 0;
			ModData.set(player, newcomer ? data.joinEra(team.era()) : data.reborn(team.era()));
			Travel.takeTools(player);
			Travel.giveTool(player);
		}
		Progression.ensureContracts(player);
	}

	/** Жара нижних слоёв: копится внизу, спадает наверху, термокостюм её сдерживает. */
	private static void heat(ServerPlayer player, boolean inMine) {
		int heat = HEAT.getOrDefault(player.getUUID(), 0);
		int depth = inMine ? Shaft.depthOf(player.getY()) : 0;
		int rate = -20;
		if (depth > 0 && depth <= Shaft.MINE_ROWS) {
			Layer layer = Layer.atRow(depth - 1);
			int hot = Math.max(0, layer.ordinal() - Layer.SLATE.ordinal() + 1);
			rate = hot == 0 ? -8 : hot > ModData.get(player).heatShield() ? hot - ModData.get(player).heatShield() : -3;
		}
		if (player.isCreative() || player.isSpectator()) {
			rate = -100;
		}
		heat = Math.clamp(heat + rate, 0, 100);
		HEAT.put(player.getUUID(), heat);
		if (heat >= 100) {
			ServerLevel level = player.level();
			player.hurtServer(level, level.damageSources().magic(), 1.0F);
			player.displayClientMessage(Component.translatable("message.digtothecenter.overheat"), true);
		}
	}

	private static void ambience(ServerPlayer player) {
		int depth = Shaft.depthOf(player.getY());
		if (depth <= 0 || depth > Shaft.MINE_ROWS) {
			return;
		}
		ParticleOptions particle = switch (Layer.atRow(depth - 1)) {
			case DIRT, CLAY -> ParticleTypes.MYCELIUM;
			case STONE, GRANITE -> ParticleTypes.ASH;
			case SLATE -> ParticleTypes.WHITE_ASH;
			case OBSIDIAN -> ParticleTypes.PORTAL;
			case MAGMA -> ParticleTypes.LAVA;
			case CORE_CRUST -> ParticleTypes.END_ROD;
		};
		player.level().sendParticles(particle, player.getX(), player.getY() + 1.5, player.getZ(), 6, 3.0, 2.0, 3.0, 0.01);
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

	/** Ставит лавку и подписи, убирает старого жителя из прошлых версий. */
	private static void keepShopkeeper(MinecraftServer server) {
		ServerLevel mine = server.getLevel(DigToTheCenter.MINE);
		if (mine == null || ModData.team(server).needsBuild()
				|| mine.players().stream().noneMatch(Travel::atShop)) {
			return;
		}
		Decor.ensure(mine);
		AABB area = new AABB(-12, Shaft.SURFACE_Y - 2, -12, 13, Shaft.SURFACE_Y + 9, 13);
		mine.getEntities((Entity) null, area, e -> e.getTags().contains(SHOP_TAG)).forEach(Entity::discard);
		label(mine, area, "entity.digtothecenter.shopkeeper", 4.5, Shaft.SURFACE_Y + 3.6, 8.0);
		label(mine, area, "block.digtothecenter.fortune_wheel", -3.5, Shaft.SURFACE_Y + 3.6, 9.8);
	}

	/** Парящая надпись: невидимая стойка для брони с именем. */
	private static void label(ServerLevel mine, AABB area, String key, double x, double y, double z) {
		String tag = "dttc_label_" + key;
		List<Entity> found = mine.getEntities((Entity) null, area, e -> e.getTags().contains(tag));
		if (!found.isEmpty()) {
			found.stream().skip(1).forEach(Entity::discard);
			return;
		}
		var stand = EntityType.ARMOR_STAND.create(mine, EntitySpawnReason.COMMAND);
		if (stand == null) {
			return;
		}
		stand.setPos(x, y, z);
		stand.setInvisible(true);
		stand.setNoGravity(true);
		stand.setInvulnerable(true);
		stand.setCustomName(Component.translatable(key));
		stand.setCustomNameVisible(true);
		stand.addTag(tag);
		mine.addFreshEntity(stand);
	}
}
