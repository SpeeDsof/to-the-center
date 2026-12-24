package dev.digtothecenter.core;

/** Неизменяемый прогресс одного игрока. xp — опыт внутри текущего уровня. */
public record PlayerProgress(int level, long xp, int upgradePoints, long blocksMined, int maxDepth) {
	public static final int MAX_LEVEL = 500;
	public static final PlayerProgress NEW = new PlayerProgress(1, 0, 0, 0, 0);

	public PlayerProgress {
		level = Math.clamp(level, 1, MAX_LEVEL);
		xp = Math.max(0, xp);
		upgradePoints = Math.max(0, upgradePoints);
		blocksMined = Math.max(0, blocksMined);
		maxDepth = Math.max(0, maxDepth);
	}

	public static long xpToNextLevel(int level) {
		return Math.round(50 * Math.pow(Math.max(1, level), 1.5));
	}

	public PlayerProgress addXp(long amount) {
		if (amount <= 0 || level >= MAX_LEVEL) {
			return this;
		}
		int newLevel = level;
		int points = upgradePoints;
		long newXp = xp + amount;
		while (newLevel < MAX_LEVEL && newXp >= xpToNextLevel(newLevel)) {
			newXp -= xpToNextLevel(newLevel);
			newLevel++;
			points++;
		}
		if (newLevel == MAX_LEVEL) {
			newXp = 0;
		}
		return new PlayerProgress(newLevel, newXp, points, blocksMined, maxDepth);
	}

	public PlayerProgress recordBlock(Layer layer) {
		return new PlayerProgress(level, xp, upgradePoints, blocksMined + 1, maxDepth).addXp(layer.xpPerBlock());
	}

	public PlayerProgress recordDepth(int depth) {
		return depth > maxDepth ? new PlayerProgress(level, xp, upgradePoints, blocksMined, depth) : this;
	}
}
