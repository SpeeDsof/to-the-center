package dev.digtothecenter.core;

/** Древо навыков: три ветки по шесть узлов. Очков не хватит на всё — приходится выбирать. */
public enum Skill {
	GRIP(0, 0, 0, 1), SPARK(0, -1, 1, 2), COOLDOWN(0, 1, 1, 2), ORE_HUNTER(0, -1, 2, 3), BLAST(0, 1, 2, 3), AFTERSHOCK(0, 0, 3, 5),
	BARGAIN(1, 0, 0, 1), POCKETS(1, -1, 1, 2), COMBO_MASTER(1, 1, 1, 2), AUTO_SELL(1, -1, 2, 3), LUCKY_WHEEL(1, 1, 2, 3), TYCOON(1, 0, 3, 5),
	LIGHT_FEET(2, 0, 0, 1), SENSE(2, -1, 1, 2), HEATPROOF(2, 1, 1, 2), ARCHAEOLOGIST(2, -1, 2, 3), IRONSKIN(2, 1, 2, 3), CORE_BREAKER(2, 0, 3, 5);

	public final int branch;
	/** Колонка внутри ветки: -1, 0 или 1. */
	public final int column;
	public final int row;
	public final int cost;

	Skill(int branch, int column, int row, int cost) {
		this.branch = branch;
		this.column = column;
		this.row = row;
		this.cost = cost;
	}

	public String id() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	public long bit() {
		return 1L << ordinal();
	}

	/** Достаточно изучить любой из предков. */
	public Skill[] parents() {
		int base = branch * 6;
		Skill[] all = values();
		return switch (ordinal() - base) {
			case 1, 2 -> new Skill[] {all[base]};
			case 3 -> new Skill[] {all[base + 1]};
			case 4 -> new Skill[] {all[base + 2]};
			case 5 -> new Skill[] {all[base + 3], all[base + 4]};
			default -> new Skill[0];
		};
	}
}
