package dev.digtothecenter.data;

/**
 * Общее состояние мира. nextRow: -1 — шахта не создана, иначе следующий ряд генерации.
 * opened — сколько печатей открыто, shards — найдено осколков текущей зоны.
 */
public record TeamData(int nextRow, int run, int opened, int shards, boolean coreDead, long money, int playSeconds, int deepest, int version, long seed, int claimed, long jackpot) {
	public static final int VERSION = 8;
	public static final TeamData NEW = new TeamData(-1, 0, 0, 0, false, 0, 0, 0, VERSION, 0, 0, 0);

	public boolean needsBuild() {
		return nextRow < 0 || version < VERSION;
	}

	public TeamData withNextRow(int v) {
		return new TeamData(v, run, opened, shards, coreDead, money, playSeconds, deepest, version, seed, claimed, jackpot);
	}

	public TeamData withOpened(int v) {
		return new TeamData(nextRow, run, v, 0, coreDead, money, playSeconds, deepest, version, seed, claimed, jackpot);
	}

	public TeamData withShards(int v) {
		return new TeamData(nextRow, run, opened, v, coreDead, money, playSeconds, deepest, version, seed, claimed, jackpot);
	}

	public TeamData withCoreDead() {
		return new TeamData(nextRow, run, opened, shards, true, money, playSeconds, deepest, version, seed, claimed, jackpot);
	}

	public TeamData withMoney(long v) {
		return new TeamData(nextRow, run, opened, shards, coreDead, Math.max(0, v), playSeconds, deepest, version, seed, claimed, jackpot);
	}

	public TeamData withPlaySeconds(int v) {
		return new TeamData(nextRow, run, opened, shards, coreDead, money, v, deepest, version, seed, claimed, jackpot);
	}

	public TeamData withDeepest(int v) {
		return new TeamData(nextRow, run, opened, shards, coreDead, money, playSeconds, v, version, seed, claimed, jackpot);
	}

	public TeamData withClaimed(int v) {
		return new TeamData(nextRow, run, opened, shards, coreDead, money, playSeconds, deepest, version, seed, v, jackpot);
	}

	public TeamData withJackpot(long v) {
		return new TeamData(nextRow, run, opened, shards, coreDead, money, playSeconds, deepest, version, seed, claimed, v);
	}

	/** Новое прохождение: новая шахта, всё с нуля. */
	public TeamData restarted(long newSeed) {
		return new TeamData(0, run + 1, 0, 0, false, 0, 0, 0, VERSION, newSeed, 0, 0);
	}
}
