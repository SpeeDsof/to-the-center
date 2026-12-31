package dev.digtothecenter.game;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import dev.digtothecenter.core.Shaft;

/** Растянутые во времени эффекты, а также частицы и звуки. */
final class Effects {
	private static final class Job {
		final int delay;
		final IntConsumer tick;
		final Runnable finish;
		int age;

		Job(int delay, IntConsumer tick, Runnable finish) {
			this.delay = delay;
			this.tick = tick;
			this.finish = finish;
		}
	}

	private static final List<Job> JOBS = new ArrayList<>();
	private static MinecraftServer owner;

	private Effects() {
	}

	static void tick(MinecraftServer server) {
		if (owner != server) {
			owner = server;
			JOBS.clear();
		}
		for (Job job : List.copyOf(JOBS)) {
			if (job.age < job.delay) {
				job.tick.accept(job.age++);
			} else {
				JOBS.remove(job);
				job.finish.run();
			}
		}
	}

	/** Выполняет tick каждый тик, а через delay тиков — finish. */
	static void later(int delay, IntConsumer tick, Runnable finish) {
		JOBS.add(new Job(delay, tick, finish));
	}

	static void puff(ServerLevel level, ParticleOptions type, Vec3 at, int count, double spread, double speed) {
		level.sendParticles(type, at.x, at.y, at.z, count, spread, spread, spread, speed);
	}

	static void sound(ServerLevel level, BlockPos at, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, at, sound, SoundSource.PLAYERS, volume, pitch);
	}

	/** Осколки из самих блоков: не чаще чем от каждого пятого. */
	static void debris(ServerLevel level, List<Shaft.Pos> area) {
		for (int i = 0; i < area.size(); i += 5) {
			Shaft.Pos p = area.get(i);
			BlockPos pos = new BlockPos(p.x(), p.y(), p.z());
			var state = level.getBlockState(pos);
			if (!state.isAir()) {
				puff(level, new BlockParticleOption(ParticleTypes.BLOCK, state), Vec3.atCenterOf(pos), 5, 0.35, 0.1);
			}
		}
	}
}
