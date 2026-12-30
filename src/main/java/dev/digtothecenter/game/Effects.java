package dev.digtothecenter.game;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.ToolTier;

/** Растянутые во времени эффекты способностей: частицы, звуки и постепенное разрушение. */
final class Effects {
	private interface Job {
		/** true — эффект закончен. */
		boolean step(int age);
	}

	private static final class Running {
		final Job job;
		int age;

		Running(Job job) {
			this.job = job;
		}
	}

	private static final List<Running> JOBS = new ArrayList<>();
	private static MinecraftServer owner;

	private Effects() {
	}

	static void tick(MinecraftServer server) {
		if (owner != server) {
			owner = server;
			JOBS.clear();
		}
		for (Running running : List.copyOf(JOBS)) {
			if (running.job.step(running.age++)) {
				JOBS.remove(running);
			}
		}
	}

	/** Выполняет tick каждый тик, а через delay тиков — finish. */
	static void later(int delay, java.util.function.IntConsumer tick, Runnable finish) {
		JOBS.add(new Running(age -> {
			if (age < delay) {
				tick.accept(age);
				return false;
			}
			finish.run();
			return true;
		}));
	}

	/**
	 * @param harvest ломает переданную часть области
	 * @param finish вызывается один раз, когда всё сломано
	 */
	static void ability(ServerPlayer player, ToolTier tier, BlockPos target, List<Shaft.Pos> area,
			Consumer<List<Shaft.Pos>> harvest, Runnable finish) {
		ServerLevel level = player.level();
		Vec3 from = player.getEyePosition().add(player.getLookAngle());
		Vec3 to = Vec3.atCenterOf(target).add(0, 0.7, 0);
		JOBS.add(new Running(age -> {
			// Игрок вышел из шахты или отключился — эффект отменяется.
			if (player.isRemoved() || player.level() != level) {
				finish.run();
				return true;
			}
			boolean done = switch (tier) {
				case STICKY_BOMB -> bomb(level, from, to, target, area, harvest, age);
				case PLASMA_CUTTER -> beam(level, from, to, target, area, harvest, age);
				case BLACK_HOLE -> hole(level, to, target, area, harvest, age);
				default -> orbital(level, to, target, area, harvest, age);
			};
			if (done) {
				finish.run();
			}
			return done;
		}));
	}

	private static boolean bomb(ServerLevel level, Vec3 from, Vec3 to, BlockPos target, List<Shaft.Pos> area,
			Consumer<List<Shaft.Pos>> harvest, int age) {
		if (age < 8) {
			// Бомба летит по дуге.
			double t = age / 8.0;
			Vec3 at = from.lerp(to, t).add(0, Math.sin(t * Math.PI) * 1.5, 0);
			puff(level, ParticleTypes.LARGE_SMOKE, at, 3, 0.08, 0);
			puff(level, ParticleTypes.FLAME, at, 2, 0.05, 0);
			return false;
		}
		if (age < 34) {
			puff(level, ParticleTypes.FLAME, to.add(0, 0.4, 0), 2, 0.05, 0.02);
			puff(level, ParticleTypes.SMOKE, to.add(0, 0.6, 0), 3, 0.1, 0.01);
			if (age % (age < 26 ? 6 : 3) == 0) {
				sound(level, target, SoundEvents.NOTE_BLOCK_HAT.value(), 1.0F, 1.0F + age / 34.0F);
			}
			return false;
		}
		debris(level, area);
		harvest.accept(area);
		puff(level, ParticleTypes.EXPLOSION_EMITTER, to, 1, 0, 0);
		puff(level, ParticleTypes.LAVA, to, 25, 1.2, 0.1);
		sound(level, target, SoundEvents.GENERIC_EXPLODE.value(), 1.2F, 0.9F);
		return true;
	}

	private static boolean beam(ServerLevel level, Vec3 from, Vec3 to, BlockPos target, List<Shaft.Pos> area,
			Consumer<List<Shaft.Pos>> harvest, int age) {
		if (age == 0) {
			for (int i = 0; i <= 30; i++) {
				puff(level, ParticleTypes.END_ROD, from.lerp(to, i / 30.0), 1, 0, 0);
			}
			sound(level, target, SoundEvents.BEACON_ACTIVATE, 1.0F, 2.0F);
		}
		int y = target.getY() - age;
		List<Shaft.Pos> row = area.stream().filter(p -> p.y() == y).toList();
		debris(level, row);
		harvest.accept(row);
		Vec3 at = new Vec3(target.getX() + 0.5, y + 0.5, target.getZ() + 0.5);
		puff(level, ParticleTypes.ELECTRIC_SPARK, at, 30, 1.0, 0.3);
		puff(level, ParticleTypes.SOUL_FIRE_FLAME, at, 8, 0.8, 0.02);
		return y <= area.stream().mapToInt(Shaft.Pos::y).min().orElse(y);
	}

	private static boolean hole(ServerLevel level, Vec3 center, BlockPos target, List<Shaft.Pos> area,
			Consumer<List<Shaft.Pos>> harvest, int age) {
		if (age == 0) {
			sound(level, target, SoundEvents.PORTAL_TRIGGER, 0.6F, 1.8F);
		}
		// Две спирали, стягивающиеся к центру.
		for (int arm = 0; arm < 2; arm++) {
			for (int i = 0; i < 14; i++) {
				double radius = 0.4 + i * 0.32;
				double angle = age * 0.45 + i * 0.5 + arm * Math.PI;
				puff(level, i < 4 ? ParticleTypes.PORTAL : ParticleTypes.REVERSE_PORTAL, center.add(Math.cos(angle) * radius, 0.5, Math.sin(angle) * radius), 2, 0.05, 0.01);
			}
		}
		puff(level, ParticleTypes.SQUID_INK, center.add(0, 0.5, 0), 10, 0.25, 0.01);
		if (age >= 14 && age % 4 == 2) {
			// Сначала всасываются дальние блоки, потом центр.
			int step = (age - 14) / 4;
			double edge = 4.0 - step;
			List<Shaft.Pos> shell = area.stream()
					.filter(p -> step >= 4 || distance(p, target) > edge * edge)
					.toList();
			debris(level, shell);
			harvest.accept(shell);
			sound(level, target, SoundEvents.ENDERMAN_TELEPORT, 0.8F, 0.6F + step * 0.2F);
		}
		if (age < 30) {
			return false;
		}
		puff(level, ParticleTypes.EXPLOSION, center, 6, 0.6, 0);
		sound(level, target, SoundEvents.GENERIC_EXPLODE.value(), 0.7F, 1.6F);
		return true;
	}

	private static boolean orbital(ServerLevel level, Vec3 center, BlockPos target, List<Shaft.Pos> area,
			Consumer<List<Shaft.Pos>> harvest, int age) {
		if (age < 30) {
			// Прицел: кольцо и луч с неба.
			double radius = 5.5 * (1 - age / 40.0);
			for (int i = 0; i < 24; i++) {
				double angle = i * Math.PI / 12 + age * 0.1;
				puff(level, ParticleTypes.FLAME, center.add(Math.cos(angle) * radius, 0.2, Math.sin(angle) * radius), 1, 0, 0);
			}
			for (int h = 0; h < 30; h += 2) {
				puff(level, ParticleTypes.END_ROD, center.add(0, h, 0), 1, 0.05 + age * 0.004, 0);
			}
			if (age % 5 == 0) {
				sound(level, target, SoundEvents.NOTE_BLOCK_PLING.value(), 1.5F, 0.6F + age / 20.0F);
			}
			return false;
		}
		int step = age - 30;
		if (step % 3 == 0) {
			int y = target.getY() - step / 3;
			List<Shaft.Pos> row = area.stream().filter(p -> p.y() == y).toList();
			debris(level, row);
			harvest.accept(row);
			Vec3 at = new Vec3(0.5, y + 0.5, 0.5);
			puff(level, ParticleTypes.EXPLOSION_EMITTER, at, 4, 3.5, 0);
			puff(level, ParticleTypes.LAVA, at, 40, 3.5, 0.1);
			sound(level, target, SoundEvents.GENERIC_EXPLODE.value(), 1.5F, 0.5F);
		}
		return target.getY() - step / 3 <= area.stream().mapToInt(Shaft.Pos::y).min().orElse(target.getY()) && step % 3 == 0;
	}

	private static double distance(Shaft.Pos p, BlockPos c) {
		double dx = p.x() - c.getX();
		double dy = p.y() - c.getY();
		double dz = p.z() - c.getZ();
		return dx * dx + dy * dy + dz * dz;
	}

	/** Осколки: частицы самих блоков, не чаще чем от каждого пятого. */
	private static void debris(ServerLevel level, List<Shaft.Pos> area) {
		for (int i = 0; i < area.size(); i += 5) {
			Shaft.Pos p = area.get(i);
			BlockPos pos = new BlockPos(p.x(), p.y(), p.z());
			var state = level.getBlockState(pos);
			if (!state.isAir()) {
				puff(level, new BlockParticleOption(ParticleTypes.BLOCK, state), Vec3.atCenterOf(pos), 6, 0.35, 0.1);
			}
		}
	}

	/** Салют над колесом после того, как барабан на экране остановится. */
	static void fireworks(ServerPlayer player, int multiplier) {
		ServerLevel level = player.level();
		Vec3 at = Vec3.atCenterOf(Decor.WHEEL).add(0, 2.5, 0);
		JOBS.add(new Running(age -> {
			if (age < 85) {
				return false;
			}
			if (age % 6 == 1) {
				puff(level, ParticleTypes.FIREWORK, at.add((age % 18 - 9) / 6.0, 0, 0), 30, 0.2, 0.18);
				sound(level, Decor.WHEEL, SoundEvents.FIREWORK_ROCKET_BLAST, 1.0F, 1.0F);
			}
			return age > 85 + multiplier * 8;
		}));
	}

	private static void puff(ServerLevel level, ParticleOptions type, Vec3 at, int count, double spread, double speed) {
		level.sendParticles(type, at.x, at.y, at.z, count, spread, spread, spread, speed);
	}

	private static void sound(ServerLevel level, BlockPos at, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, at, sound, SoundSource.PLAYERS, volume, pitch);
	}
}
