package dev.digtothecenter.core;

/** Способности на клавишах Z, X, C, B. Уровни выдают святилища глубин (см. Site). */
public enum Ability {
	DYNAMITE("dynamite", 10), LASER("laser", 20), BLACK_HOLE("black_hole", 40), LIGHTNING("lightning", 14);

	public static final int MAX_LEVEL = 2;

	public final String id;
	public final int cooldownSeconds;

	Ability(String id, int cooldownSeconds) {
		this.id = id;
		this.cooldownSeconds = cooldownSeconds;
	}
}
