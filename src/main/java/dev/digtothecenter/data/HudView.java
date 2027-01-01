package dev.digtothecenter.data;

/**
 * То, что клиенту нужно сверх личных данных. radar*: расстояние до осколка (-1 — нет),
 * угол относительно взгляда и разница по высоте. cd* — остаток перезарядки в процентах.
 */
public record HudView(long balance, int opened, int shards, int radarDistance, int radarAngle, int radarDy,
		int combo, int rushSeconds, int heat, int cd0, int cd1, int cd2, boolean coreDead, int offeredCommon, int offeredRare) {
	public static final HudView EMPTY = new HudView(0, 0, 0, -1, 0, 0, 0, 0, 0, 0, 0, 0, false, 0, 0);

	public int cooldown(int ability) {
		return ability == 0 ? cd0 : ability == 1 ? cd1 : cd2;
	}
}
