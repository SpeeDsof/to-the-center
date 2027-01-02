package dev.digtothecenter.mob;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import dev.digtothecenter.game.Combat;

/** Один класс на всех врагов шахты: различаются видом. */
public class MineMob extends Monster {
	private final MobKind kind;
	private int special = 40;

	public MineMob(EntityType<? extends Monster> type, Level level, MobKind kind) {
		super(type, level);
		this.kind = kind;
		goalSelector.addGoal(0, new FloatGoal(this));
		if (kind == MobKind.WRAITH) {
			setNoGravity(true);
		} else {
			if (kind == MobKind.CRAWLER) {
				goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.45F));
			}
			goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, true));
			goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
		}
		goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
	}

	public MobKind kind() {
		return kind;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		LivingEntity target = getTarget();
		if (kind == MobKind.WRAITH) {
			hover(target);
		}
		if (target == null || !target.isAlive() || kind == MobKind.WARDEN || kind == MobKind.CRAWLER || --special > 0) {
			return;
		}
		double distance = distanceTo(target);
		float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
		switch (kind) {
			case MINER -> {
				if (distance > 3.5 && distance < 18) {
					// Бросает заряд под ноги: видно кольцо, можно отбежать.
					Combat.strike(level, target.position(), 2.3, 28, damage, ParticleTypes.SMOKE, true);
					playSound(SoundEvents.TNT_PRIMED, 1.0F, 1.2F);
					special = 70;
				}
			}
			case GOLEM -> {
				if (distance < 5.5) {
					Combat.strike(level, position(), 4.2, 24, damage * 1.2F, ParticleTypes.CRIT, false);
					playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.4F, 0.5F);
					setDeltaMovement(getDeltaMovement().add(0, 0.42, 0));
					special = 90;
				}
			}
			case WRAITH -> {
				if (distance < 20) {
					Combat.bolt(level, getEyePosition(), target.position(), damage);
					playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0F, 1.5F);
					special = 55;
				}
			}
			default -> {
			}
		}
	}

	/** Призрак парит в нескольких блоках от цели и чуть выше неё. */
	private void hover(LivingEntity target) {
		if (target == null) {
			setDeltaMovement(getDeltaMovement().scale(0.9));
			return;
		}
		Vec3 away = position().subtract(target.position()).multiply(1, 0, 1);
		away = away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize();
		Vec3 wanted = target.position().add(away.scale(5)).add(0, 1.6 + Math.sin(tickCount * 0.1) * 0.4, 0);
		Vec3 step = wanted.subtract(position());
		if (step.length() > 1) {
			step = step.normalize();
		}
		setDeltaMovement(getDeltaMovement().scale(0.75).add(step.scale(0.08)));
		getLookControl().setLookAt(target, 30, 30);
		setYRot((float) Math.toDegrees(Math.atan2(-(target.getX() - getX()), target.getZ() - getZ())));
		yBodyRot = getYRot();
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		if (!(target instanceof ServerPlayer player)) {
			return super.doHurtTarget(level, target);
		}
		// Урон не зависит от сложности мира: его снижает только прокачка брони.
		Combat.hurt(player, (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
		player.knockback(kind == MobKind.GOLEM || kind == MobKind.WARDEN ? 1.1 : 0.35, getX() - player.getX(), getZ() - player.getZ());
		player.hurtMarked = true;
		return true;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return super.hurtServer(level, source, amount);
		}
		// Свои взрывы и удары друг друга не ранят.
		if (source.getEntity() instanceof MineMob) {
			return false;
		}
		if (kind == MobKind.WARDEN) {
			if (source.getDirectEntity() instanceof ServerPlayer player && Combat.bossMelee(player, this, amount)) {
				level.broadcastDamageEvent(this, source);
				return true;
			}
			return false;
		}
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt && source.getDirectEntity() instanceof ServerPlayer player) {
			Combat.afterMelee(player, this, amount);
		}
		return hurt;
	}

	@Override
	public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
		return false;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return switch (kind) {
			case CRAWLER -> SoundEvents.SILVERFISH_AMBIENT;
			case MINER -> SoundEvents.HUSK_AMBIENT;
			case GOLEM -> SoundEvents.AMETHYST_BLOCK_CHIME;
			case WRAITH -> SoundEvents.PHANTOM_AMBIENT;
			case WARDEN -> SoundEvents.WARDEN_AMBIENT;
		};
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return switch (kind) {
			case CRAWLER -> SoundEvents.SILVERFISH_HURT;
			case MINER -> SoundEvents.HUSK_HURT;
			case GOLEM -> SoundEvents.AMETHYST_BLOCK_BREAK;
			case WRAITH -> SoundEvents.PHANTOM_HURT;
			case WARDEN -> SoundEvents.WARDEN_HURT;
		};
	}

	@Override
	protected SoundEvent getDeathSound() {
		return switch (kind) {
			case CRAWLER -> SoundEvents.SILVERFISH_DEATH;
			case MINER -> SoundEvents.HUSK_DEATH;
			case GOLEM -> SoundEvents.IRON_GOLEM_DEATH;
			case WRAITH -> SoundEvents.PHANTOM_DEATH;
			case WARDEN -> SoundEvents.WARDEN_DEATH;
		};
	}
}
