package dev.digtothecenter.game;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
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
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.content.MineBlock;
import dev.digtothecenter.core.Ability;
import dev.digtothecenter.core.Gear;
import dev.digtothecenter.core.Offering;
import dev.digtothecenter.core.Zone;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Relic;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.Vault;
import dev.digtothecenter.core.Wheel;
import dev.digtothecenter.core.Worldgen;
import dev.digtothecenter.data.HudView;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.data.TeamData;

public final class GameEvents {
	private static final Map<UUID, Integer> HEAT = new HashMap<>();
	private static int ticks;

	private GameEvents() {
	}

	public static void register() {
		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
			if (world.dimension() != DigToTheCenter.MINE || player.isCreative()) {
				return true;
			}
			if (!(state.getBlock() instanceof MineBlock block) || !(player instanceof ServerPlayer serverPlayer)) {
				return false;
			}
			// Ядро не ломается.
			if (block.kind() == MineBlock.Kind.CORE) {
				return false;
			}
			PlayerData data = ModData.get(player);
			if (block.kind() == MineBlock.Kind.ORE && data.bagSize() >= data.capacity() && !data.has(Relic.COURIER)) {
				player.displayClientMessage(Component.translatable("message.digtothecenter.bag_full"), true);
				return false;
			}
			return true;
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
			ModData.set(player, ModData.get(player).loseHalfBag());
			HEAT.remove(player.getUUID());
			Travel.toSurface(player);
			Boss.rescued();
			Notify.event(player, "rescued", 0xFFFF5050);
			return false;
		});

		Combat.register();

		ServerTickEvents.END_SERVER_TICK.register(GameEvents::tick);
	}

	private static void tick(MinecraftServer server) {
		ShaftGenerator.tick(server);
		Rush.tick(server);
		Effects.tick(server);
		Trials.tick(server);
		Sites.tick(server);
		Boss.tick(server);
		ticks++;
		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		if (ticks % 20 == 0 && players.stream().anyMatch(Travel::inMine)) {
			TeamData team = ModData.team(server);
			if (!team.coreDead() && !team.needsBuild()) {
				ModData.setTeam(server, team.withPlaySeconds(team.playSeconds() + 1));
			}
		}
		if (ticks % 5 != 0) {
			return;
		}
		for (ServerPlayer player : players) {
			boolean inMine = Travel.inMine(player);
			if (inMine) {
				sync(server, player);
			}
			attributes(player, inMine);
			if (ticks % 20 == 0) {
				heat(player, inMine);
				if (inMine) {
					upkeep(player);
				}
			}
			if (inMine) {
				view(server, player);
			}
		}
		if (ticks % 40 == 0) {
			keepCamp(server);
		}
	}

	/** Старые миры перестраиваются, отставшие от нового прохождения начинают заново. */
	private static void sync(MinecraftServer server, ServerPlayer player) {
		TeamData team = ModData.team(server);
		if (team.needsBuild()) {
			Travel.toSurface(player);
			return;
		}
		PlayerData data = ModData.get(player);
		if (data.run() != team.run()) {
			ModData.set(player, PlayerData.fresh(team.run()));
			player.removeAttached(ModData.FACE_POS);
			Travel.giveTool(player);
			return;
		}
		// Добытое командой достаётся и тем, кто подключился позже.
		PlayerData synced = data.withSites(team.claimed());
		if (!synced.equals(data)) {
			ModData.set(player, synced);
			Travel.giveTool(player);
			data = synced;
		}
		// Наверху рюкзак сам уезжает на склад.
		if (player.getY() >= Shaft.SURFACE_Y + 1 && data.bagSize() > 0) {
			ModData.set(player, data.deposit());
			player.displayClientMessage(Component.translatable("message.digtothecenter.deposited", data.bagSize()), true);
		}
		int depth = Math.min(Shaft.depthOf(player.getY()), Shaft.FLOOR_ROW);
		if (depth > team.deepest()) {
			ModData.setTeam(server, ModData.team(server).withDeepest(depth));
		}
	}

	private static void attributes(ServerPlayer player, boolean inMine) {
		PlayerData d = ModData.get(player);
		int boots = d.gear(Gear.BOOTS);
		modifier(player, Attributes.BLOCK_BREAK_SPEED, "power", inMine ? d.powerBonus() : 0, true);
		modifier(player, Attributes.MOVEMENT_SPEED, "speed", inMine ? d.speedBonus() : 0, true);
		modifier(player, Attributes.JUMP_STRENGTH, "jump", inMine && boots >= 2 ? 0.08 : 0, false);
		modifier(player, Attributes.STEP_HEIGHT, "step", inMine && boots >= 1 ? 0.4 : 0, false);
		modifier(player, Attributes.ARMOR, "armor", inMine ? 4 + 3 * d.gear(Gear.ARMOR) : 0, false);
		modifier(player, Attributes.MAX_HEALTH, "health", inMine ? d.bonusHealth() : 0, false);
		// База игрока — 1 урон, остальное даёт инструмент и клинок.
		modifier(player, Attributes.ATTACK_DAMAGE, "attack", inMine ? d.attackDamage() - 1 : 0, false);
	}

	private static void modifier(ServerPlayer player, Holder<Attribute> attribute, String name, double amount, boolean multiply) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		if (amount > 0) {
			instance.addOrUpdateTransientModifier(new AttributeModifier(DigToTheCenter.id(name), amount,
					multiply ? AttributeModifier.Operation.ADD_MULTIPLIED_BASE : AttributeModifier.Operation.ADD_VALUE));
		} else {
			instance.removeModifier(DigToTheCenter.id(name));
		}
	}

	/** Жара Мантии: копится внизу, спадает выше, термокостюм её сдерживает. */
	private static void heat(ServerPlayer player, boolean inMine) {
		int heat = HEAT.getOrDefault(player.getUUID(), 0);
		int depth = inMine ? Shaft.depthOf(player.getY()) : 0;
		int zone = depth > 0 ? Shaft.zoneOf(depth - 1) : -1;
		int rate = -20;
		if (zone == 4 || zone == 5) {
			int hot = zone == 4 ? 2 : 5;
			int shield = ModData.get(player).heatShield();
			rate = hot > shield ? hot - shield : -5;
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

	/** Раз в секунду: свет, сытость, восстановление и атмосфера зоны. */
	private static void upkeep(ServerPlayer player) {
		player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, true, false, false));
		player.getFoodData().setFoodLevel(20);
		if (ModData.get(player).has(Relic.REGEN) || ModData.get(player).gear(Gear.HEALTH) >= Gear.HEALTH.milestone()) {
			player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false, true));
		} else if (player.getY() >= Shaft.SURFACE_Y) {
			player.heal(2);
		}
		int depth = Shaft.depthOf(player.getY());
		if (depth <= 0 || depth > Shaft.ARENA_TOP) {
			return;
		}
		ParticleOptions particle = switch (Shaft.zoneOf(depth - 1)) {
			case 0 -> ParticleTypes.MYCELIUM;
			case 1 -> ParticleTypes.ASH;
			case 2 -> ParticleTypes.ENCHANT;
			case 3 -> ParticleTypes.WHITE_ASH;
			case 4 -> ParticleTypes.PORTAL;
			default -> ParticleTypes.LAVA;
		};
		player.level().sendParticles(particle, player.getX(), player.getY() + 1.5, player.getZ(), 6, 3.0, 2.0, 3.0, 0.01);
	}

	private static void view(MinecraftServer server, ServerPlayer player) {
		TeamData team = ModData.team(server);
		HudView.Target shard = HudView.Target.NONE;
		HudView.Target site = HudView.Target.NONE;
		if (!team.needsBuild() && team.opened() < 6 && team.nextRow() > Shaft.FLOOR_ROW) {
			if (team.shards() < Worldgen.SHARDS) {
				BlockPos pos = nearestShard(player.level(), team, player.position());
				if (pos != null) {
					shard = aim(player, pos, 0);
				}
			}
			int zone = team.opened();
			for (Vault vault : ShaftGenerator.layout(team.seed(), zone).vaults()) {
				if (vault.site().claimed(team.claimed())) {
					continue;
				}
				BlockPos pos = new BlockPos(vault.x(), Shaft.yOf(zone * Shaft.ZONE_HEIGHT + vault.row()), vault.z());
				HudView.Target found = aim(player, pos, vault.site().ordinal());
				if (site.distance() < 0 || found.distance() + Math.abs(found.dy()) < site.distance() + Math.abs(site.dy())) {
					site = found;
				}
			}
		}
		List<PlayerData> wallet = server.getPlayerList().getPlayers().stream().map(ModData::get).toList();
		Zone sealed = Zone.byIndex(team.opened());
		List<Integer> cooldowns = Arrays.stream(Ability.values()).map(a -> MineActions.cooldownPercent(player, a)).toList();
		HudView view = new HudView(ModData.balance(player), team.opened(), team.shards(), shard, site,
				Rush.combo(player), Rush.seconds(), HEAT.getOrDefault(player.getUUID(), 0), cooldowns, team.coreDead(),
				Math.min(Offering.COMMON, Offering.total(wallet, sealed.common())),
				Math.min(Offering.RARE, Offering.total(wallet, sealed.rare())),
				team.claimed(), Wheel.JACKPOT_SEED + team.jackpot());
		if (!view.equals(player.getAttached(ModData.VIEW))) {
			player.setAttached(ModData.VIEW, view);
		}
	}

	private static BlockPos nearestShard(ServerLevel level, TeamData team, Vec3 from) {
		int zone = team.opened();
		BlockPos best = null;
		for (int[] s : ShaftGenerator.layout(team.seed(), zone).shards()) {
			BlockPos pos = new BlockPos(s[1], Shaft.yOf(zone * Shaft.ZONE_HEIGHT + s[0]), s[2]);
			if (level.getBlockState(pos).getBlock() instanceof MineBlock b && b.kind() == MineBlock.Kind.SHARD
					&& (best == null || from.distanceToSqr(Vec3.atCenterOf(pos)) < from.distanceToSqr(Vec3.atCenterOf(best)))) {
				best = pos;
			}
		}
		return best;
	}

	private static HudView.Target aim(ServerPlayer player, BlockPos target, int id) {
		Vec3 delta = Vec3.atCenterOf(target).subtract(player.position());
		double yaw = Math.toDegrees(Math.atan2(-delta.x, delta.z));
		return new HudView.Target((int) Math.round(Math.hypot(delta.x, delta.z)),
				Math.floorMod((int) Math.round(yaw - player.getYRot()), 360), (int) Math.round(delta.y), id);
	}

	/** Постройки лагеря на месте, подписи не двоятся. */
	private static void keepCamp(MinecraftServer server) {
		ServerLevel mine = server.getLevel(DigToTheCenter.MINE);
		if (mine == null || ModData.team(server).needsBuild() || mine.players().stream().noneMatch(Travel::atCamp)) {
			return;
		}
		Decor.ensure(mine);
		label(mine, "entity.digtothecenter.shopkeeper", Decor.SHOPKEEPER.getX() + 0.5, Shaft.SURFACE_Y + 3.6, Decor.SHOPKEEPER.getZ() - 2.7);
		label(mine, "block.digtothecenter.fortune_wheel", Decor.WHEEL.getX() + 0.5, Shaft.SURFACE_Y + 3.6, Decor.WHEEL.getZ() - 0.2);
	}

	private static void label(ServerLevel mine, String key, double x, double y, double z) {
		String tag = "dttc_label_" + key;
		List<Entity> found = mine.getEntities((Entity) null, new AABB(x - 2, y - 2, z - 2, x + 2, y + 2, z + 2),
				e -> e.getTags().contains(tag));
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
