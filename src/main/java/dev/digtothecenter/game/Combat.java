package dev.digtothecenter.game;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;

import dev.digtothecenter.core.Gear;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.Zone;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.mob.MineMob;
import dev.digtothecenter.mob.MobKind;

/** Бой: удары по площади с предупреждением, урон по игроку и награда за врагов. */
public final class Combat {
	private static boolean sweeping;

	private Combat() {
	}

	static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof MineMob mob && source.getEntity() instanceof ServerPlayer player && mob.kind() != MobKind.WARDEN) {
				int zone = Shaft.zoneOf(Shaft.rowOf((int) Math.floor(mob.getY())));
				long coins = Zone.byIndex(zone).rockValue * (mob.kind() == MobKind.GOLEM ? 80L : 25L);
				ModData.set(player, ModData.get(player).addEarned(coins));
				ModData.setBalance(player, ModData.balance(player) + coins);
			}
		});
	}

	public static void hurt(ServerPlayer player, float damage) {
		MineActions.hurt(player, damage);
	}

	/** Кольцо на полу предупреждает, через delay тиков всё внутри получает урон. */
	public static void strike(ServerLevel level, Vec3 at, double radius, int delay, float damage, ParticleOptions warn,
			boolean explosion) {
		Effects.later(delay, age -> {
			if (age % 3 == 0) {
				int points = (int) (radius * 7) + 6;
				for (int i = 0; i < points; i++) {
					double angle = i * Math.PI * 2 / points;
					Effects.puff(level, ParticleTypes.FLAME, at.add(Math.cos(angle) * radius, 0.15, Math.sin(angle) * radius), 1, 0, 0);
				}
				Effects.puff(level, warn, at.add(0, 0.4, 0), 6, radius / 3, 0.01);
			}
		}, () -> {
			Effects.puff(level, ParticleTypes.EXPLOSION, at.add(0, 0.5, 0), explosion ? 4 : 2, radius / 3, 0);
			level.playSound(null, BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE,
					0.7F, explosion ? 1.3F : 0.8F);
			for (ServerPlayer player : level.players()) {
				double flat = Math.hypot(player.getX() - at.x, player.getZ() - at.z);
				if (flat <= radius && Math.abs(player.getY() - at.y) < 1.6) {
					hurt(player, damage);
				}
			}
		});
	}

	/** Сгусток призрака: летит к точке, где стоял игрок. */
	public static void bolt(ServerLevel level, Vec3 from, Vec3 to, float damage) {
		Vec3 end = to.add(0, 0.9, 0);
		Effects.later(16, age -> Effects.puff(level, ParticleTypes.SOUL_FIRE_FLAME, from.lerp(end, age / 16.0), 5, 0.12, 0.01),
				() -> {
					Effects.puff(level, ParticleTypes.REVERSE_PORTAL, end, 30, 0.5, 0.1);
					for (ServerPlayer player : level.players()) {
						if (player.position().add(0, 0.9, 0).distanceToSqr(end) < 2.2) {
							hurt(player, damage);
						}
					}
				});
	}

	public static boolean bossMelee(ServerPlayer player, MineMob boss, float amount) {
		return Boss.melee(player, boss, amount);
	}

	/** Умения клинка: размах по соседям с 3 уровня, на 6 — лечение ударом. */
	public static void afterMelee(ServerPlayer player, MineMob hit, float amount) {
		PlayerData data = ModData.get(player);
		if (sweeping || data.gear(Gear.BLADE) < 3) {
			return;
		}
		sweeping = true;
		ServerLevel level = player.level();
		for (MineMob other : level.getEntitiesOfClass(MineMob.class, hit.getBoundingBox().inflate(2.5),
				m -> m != hit && m.isAlive() && m.kind() != MobKind.WARDEN)) {
			other.hurtServer(level, level.damageSources().playerAttack(player), amount * 0.6F);
		}
		Effects.puff(level, ParticleTypes.SWEEP_ATTACK, hit.position().add(0, 1, 0), 1, 0, 0);
		if (data.gear(Gear.BLADE) >= 6) {
			player.heal(1);
		}
		sweeping = false;
	}
}
