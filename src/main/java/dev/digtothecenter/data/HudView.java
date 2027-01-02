package dev.digtothecenter.data;

import java.util.List;

/**
 * То, что клиенту нужно сверх личных данных. shard и site — куда показывать стрелки,
 * cooldowns — остаток перезарядки в процентах, claimed — маска захваченных кузниц и святилищ.
 */
public record HudView(long balance, int opened, int shards, Target shard, Target site,
		int combo, int rushSeconds, int heat, List<Integer> cooldowns, boolean coreDead, int offeredCommon, int offeredRare,
		int claimed, long jackpot) {
	/** distance: -1 — цели нет; angle — угол относительно взгляда; dy — разница по высоте; id — номер места. */
	public record Target(int distance, int angle, int dy, int id) {
		public static final Target NONE = new Target(-1, 0, 0, 0);
	}

	public static final HudView EMPTY = new HudView(0, 0, 0, Target.NONE, Target.NONE, 0, 0, 0, List.of(), false, 0, 0, 0, 0);

	public int cooldown(int ability) {
		return ability < cooldowns.size() ? cooldowns.get(ability) : 0;
	}
}
