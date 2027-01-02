package dev.digtothecenter.mob;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

import dev.digtothecenter.DigToTheCenter;

public final class ModMobs {
	public static final Map<MobKind, EntityType<MineMob>> TYPES = new EnumMap<>(MobKind.class);

	private ModMobs() {
	}

	public static void initialize() {
		for (MobKind kind : MobKind.values()) {
			ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, DigToTheCenter.id(kind.id));
			EntityType<MineMob> type = EntityType.Builder
					.<MineMob>of((t, level) -> new MineMob(t, level, kind), MobCategory.MONSTER)
					.sized(kind.width, kind.height).clientTrackingRange(10).build(key);
			Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type);
			TYPES.put(kind, type);
			FabricDefaultAttributeRegistry.register(type, Monster.createMonsterAttributes()
					.add(Attributes.MAX_HEALTH, kind.health)
					.add(Attributes.ATTACK_DAMAGE, kind.damage)
					.add(Attributes.MOVEMENT_SPEED, kind.speed)
					.add(Attributes.KNOCKBACK_RESISTANCE, kind.knockbackResistance)
					.add(Attributes.FOLLOW_RANGE, 40));
		}
	}

	/** Появление врага с усилением по зоне (0..5). strength — добавочный множитель здоровья. */
	public static MineMob spawn(ServerLevel level, MobKind kind, double x, double y, double z, int zone, double strength,
			String tag) {
		MineMob mob = TYPES.get(kind).create(level, EntitySpawnReason.COMMAND);
		if (mob == null) {
			return null;
		}
		mob.setPos(x, y, z);
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(x, y, z)), EntitySpawnReason.COMMAND, null);
		if (kind != MobKind.WARDEN) {
			scale(mob, Attributes.MAX_HEALTH, (1 + 0.25 * zone) * strength);
			scale(mob, Attributes.ATTACK_DAMAGE, 1 + 0.13 * zone);
			mob.setHealth(mob.getMaxHealth());
		}
		mob.setPersistenceRequired();
		mob.addTag(tag);
		level.addFreshEntity(mob);
		return mob;
	}

	private static void scale(MineMob mob, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
			double factor) {
		AttributeInstance instance = mob.getAttribute(attribute);
		if (instance != null) {
			instance.setBaseValue(instance.getBaseValue() * factor);
		}
	}
}
