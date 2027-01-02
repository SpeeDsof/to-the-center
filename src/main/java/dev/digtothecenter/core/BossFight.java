package dev.digtothecenter.core;

/** Правила боя с Хранителем Ядра: щит держат пилоны, на 2/3 и 1/3 здоровья он поднимается снова. */
public final class BossFight {
	public enum Result {
		BLOCKED, HIT, SHIELD_UP, DEAD
	}

	private final long maxHp;
	private long hp;
	private int phase = 1;
	private boolean shield = true;

	public BossFight(int players) {
		maxHp = Math.round(11_000 * (1 + 0.7 * (Math.max(1, players) - 1)));
		hp = maxHp;
	}

	public long hp() {
		return hp;
	}

	public long maxHp() {
		return maxHp;
	}

	public int phase() {
		return phase;
	}

	public boolean shield() {
		return shield;
	}

	/** Ярость: последняя часть боя. */
	public boolean enraged() {
		return hp > 0 && hp < maxHp / 6;
	}

	public void breakShield() {
		shield = false;
	}

	/** Лечение в пределах текущей фазы: когда Хранитель повалил игрока. */
	public void heal(long amount) {
		long ceiling = phase == 1 ? maxHp : phase == 2 ? maxHp * 2 / 3 : maxHp / 3;
		hp = Math.min(ceiling, hp + Math.max(0, amount));
	}

	public Result damage(long amount) {
		if (shield || hp <= 0) {
			return Result.BLOCKED;
		}
		long floor = phase == 1 ? maxHp * 2 / 3 : phase == 2 ? maxHp / 3 : 0;
		hp = Math.max(floor, hp - Math.max(1, amount));
		if (hp == 0) {
			return Result.DEAD;
		}
		if (hp == floor) {
			phase++;
			shield = true;
			return Result.SHIELD_UP;
		}
		return Result.HIT;
	}

	/** Урон способности по любому врагу. */
	public static long abilityDamage(PlayerData data, Ability ability) {
		int base = switch (ability) {
			case DYNAMITE -> 60;
			case LASER -> 100;
			case BLACK_HOLE -> 150;
			case LIGHTNING -> 80;
		};
		return Math.round(base * data.ability(ability) * data.abilityPower());
	}

	/** Сколько получает Хранитель от удара (raw — урон замаха) с учётом реликвии. */
	public static long onBoss(PlayerData data, double raw) {
		return Math.round(Math.min(raw, 60) * (data.has(Relic.SLAYER) ? 1.5 : 1));
	}
}
