package dev.digtothecenter.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Неизменяемые данные одного игрока. */
public record PlayerData(long money, long earned, long xp, int level, long blocksMined,
		long bagCount, long bagValue, int tool, List<Integer> upgrades) {
	public static final int MAX_LEVEL = 500;
	public static final PlayerData NEW = new PlayerData(0, 0, 0, 1, 0, 0, 0, 0, List.of());

	public PlayerData {
		money = Math.max(0, money);
		level = Math.clamp(level, 1, MAX_LEVEL);
		tool = Math.clamp(tool, 0, ToolTier.values().length - 1);
		upgrades = List.copyOf(upgrades);
	}

	public int upgrade(Upgrade u) {
		return u.ordinal() < upgrades.size() ? upgrades.get(u.ordinal()) : 0;
	}

	public long capacity() {
		long l = upgrade(Upgrade.BACKPACK);
		return 100 * (1 + l) * (2 + l) / 2;
	}

	public double multiplier() {
		return 1 + 0.25 * upgrade(Upgrade.INCOME) + 0.02 * (level - 1);
	}

	/** Прибавка к скорости ломания: 0.3 означает +30%. */
	public double powerBonus() {
		return 0.3 * upgrade(Upgrade.POWER);
	}

	public double speedBonus() {
		return 0.06 * upgrade(Upgrade.SPEED);
	}

	public double luckChance() {
		return 0.02 * upgrade(Upgrade.LUCK);
	}

	public static long xpToNextLevel(int level) {
		return Math.round(50 * Math.pow(Math.max(1, level), 1.5));
	}

	/** Учитывает сломанные блоки: опыт и счётчик. */
	public PlayerData mined(long blocks, long gainedXp) {
		long newXp = xp + Math.max(0, gainedXp);
		int newLevel = level;
		while (newLevel < MAX_LEVEL && newXp >= xpToNextLevel(newLevel)) {
			newXp -= xpToNextLevel(newLevel);
			newLevel++;
		}
		if (newLevel == MAX_LEVEL) {
			newXp = 0;
		}
		return new PlayerData(money, earned, newXp, newLevel, blocksMined + blocks, bagCount, bagValue, tool, upgrades);
	}

	/** Кладёт в рюкзак столько, сколько влезает; ценность — пропорционально. */
	public PlayerData store(long count, long value) {
		long fits = Math.min(count, Math.max(0, capacity() - bagCount));
		if (fits <= 0) {
			return this;
		}
		long storedValue = fits == count ? value : value * fits / count;
		return new PlayerData(money, earned, xp, level, blocksMined, bagCount + fits, bagValue + storedValue, tool, upgrades);
	}

	public PlayerData emptyBag() {
		return new PlayerData(money, earned, xp, level, blocksMined, 0, 0, tool, upgrades);
	}

	public PlayerData withMoney(long newMoney) {
		return new PlayerData(newMoney, earned, xp, level, blocksMined, bagCount, bagValue, tool, upgrades);
	}

	public PlayerData addEarned(long amount) {
		return new PlayerData(money, earned + amount, xp, level, blocksMined, bagCount, bagValue, tool, upgrades);
	}

	public PlayerData withTool(int newTool) {
		return new PlayerData(money, earned, xp, level, blocksMined, bagCount, bagValue, newTool, upgrades);
	}

	public PlayerData levelUp(Upgrade u) {
		List<Integer> copy = new ArrayList<>(upgrades);
		copy.addAll(Collections.nCopies(Math.max(0, Upgrade.values().length - copy.size()), 0));
		copy.set(u.ordinal(), copy.get(u.ordinal()) + 1);
		return new PlayerData(money, earned, xp, level, blocksMined, bagCount, bagValue, tool, copy);
	}
}
