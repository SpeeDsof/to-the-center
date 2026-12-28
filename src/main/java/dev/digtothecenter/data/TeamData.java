package dev.digtothecenter.data;

/** Общее состояние мира. nextRow: -1 — шахта не создана, иначе следующий ряд генерации. */
public record TeamData(int nextRow, int deepest, boolean completed, long money) {
	public static final TeamData NEW = new TeamData(-1, 0, false, 0);

	public TeamData withNextRow(int row) {
		return new TeamData(row, deepest, completed, money);
	}

	public TeamData withDeepest(int depth) {
		return new TeamData(nextRow, depth, completed, money);
	}

	public TeamData withCompleted() {
		return new TeamData(nextRow, deepest, true, money);
	}

	public TeamData withMoney(long amount) {
		return new TeamData(nextRow, deepest, completed, Math.max(0, amount));
	}
}
