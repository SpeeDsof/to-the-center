package dev.digtothecenter.mob;

/** Свои враги шахты и их базовые характеристики (усиливаются с глубиной). */
public enum MobKind {
	CRAWLER("crawler", 32, 6, 0.34, 0.1, 0.9F, 0.7F),
	MINER("miner", 55, 8, 0.27, 0.2, 0.7F, 1.95F),
	GOLEM("golem", 140, 10, 0.23, 0.8, 1.3F, 2.4F),
	WRAITH("wraith", 45, 6, 0.25, 0.4, 0.8F, 1.6F),
	WARDEN("warden", 1000, 12, 0.27, 1.0, 2.4F, 4.0F);

	public final String id;
	public final double health;
	public final double damage;
	public final double speed;
	public final double knockbackResistance;
	public final float width;
	public final float height;

	MobKind(String id, double health, double damage, double speed, double knockbackResistance, float width, float height) {
		this.id = id;
		this.health = health;
		this.damage = damage;
		this.speed = speed;
		this.knockbackResistance = knockbackResistance;
		this.width = width;
		this.height = height;
	}
}
