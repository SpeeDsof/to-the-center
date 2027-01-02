package dev.digtothecenter.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Места в глубине, где выдаются инструменты и способности: по два на зону.
 * Кузница даёт инструмент, святилище — уровень способности. Захваченные хранятся битовой маской команды.
 */
public enum Site {
	HAMMER_FORGE(0, Tool.HAMMER), DYNAMITE_SHRINE(0, Ability.DYNAMITE, 1),
	DRILL_FORGE(1, Tool.DRILL), LASER_SHRINE(1, Ability.LASER, 1),
	STORM_SHRINE(2, Ability.LIGHTNING, 1), POWDER_SHRINE(2, Ability.DYNAMITE, 2),
	DIAMOND_FORGE(3, Tool.DIAMOND_DRILL), VOID_SHRINE(3, Ability.BLACK_HOLE, 1),
	THUNDER_SHRINE(4, Ability.LIGHTNING, 2), PRISM_SHRINE(4, Ability.LASER, 2),
	PLASMA_FORGE(5, Tool.PLASMA_DRILL), SINGULARITY_SHRINE(5, Ability.BLACK_HOLE, 2);

	public final int zone;
	public final Tool tool;
	public final Ability ability;
	public final int level;

	Site(int zone, Tool tool) {
		this.zone = zone;
		this.tool = tool;
		this.ability = null;
		this.level = 0;
	}

	Site(int zone, Ability ability, int level) {
		this.zone = zone;
		this.tool = null;
		this.ability = ability;
		this.level = level;
	}

	public String id() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	public boolean forge() {
		return tool != null;
	}

	public int bit() {
		return 1 << ordinal();
	}

	public boolean claimed(int mask) {
		return (mask & bit()) != 0;
	}

	public static List<Site> of(int zone) {
		List<Site> result = new ArrayList<>();
		for (Site s : values()) {
			if (s.zone == zone) {
				result.add(s);
			}
		}
		return result;
	}

	public static boolean zoneDone(int zone, int mask) {
		return of(zone).stream().allMatch(s -> s.claimed(mask));
	}

	/** Лучший из добытых инструментов. */
	public static int tool(int mask) {
		int best = 0;
		for (Site s : values()) {
			if (s.tool != null && s.claimed(mask)) {
				best = Math.max(best, s.tool.ordinal());
			}
		}
		return best;
	}

	public static int level(Ability ability, int mask) {
		int best = 0;
		for (Site s : values()) {
			if (s.ability == ability && s.claimed(mask)) {
				best = Math.max(best, s.level);
			}
		}
		return best;
	}
}
