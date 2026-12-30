package dev.digtothecenter.data;

/**
 * Общее состояние мира. nextRow: -1 — шахта не создана, иначе следующий ряд генерации.
 * era растёт с каждым перерождением, version — формат построенной шахты.
 */
public record TeamData(int nextRow, int deepest, boolean completed, long money, int era, int version) {
	public static final int VERSION = 6;
	public static final TeamData NEW = new TeamData(-1, 0, false, 0, 0, VERSION);

	public boolean needsBuild() {
		return nextRow < 0 || version < VERSION;
	}

	public TeamData withNextRow(int row) {
		return new TeamData(row, deepest, completed, money, era, version);
	}

	public TeamData withDeepest(int depth) {
		return new TeamData(nextRow, depth, completed, money, era, version);
	}

	public TeamData withCompleted() {
		return new TeamData(nextRow, deepest, true, money, era, version);
	}

	public TeamData withMoney(long amount) {
		return new TeamData(nextRow, deepest, completed, Math.max(0, amount), era, version);
	}

	/** Свежая шахта текущей версии; деньги общего бюджета сохраняются, если не новая эпоха. */
	public TeamData rebuilt(int newEra) {
		return new TeamData(0, 0, false, newEra == era ? money : 0, newEra, VERSION);
	}
}
