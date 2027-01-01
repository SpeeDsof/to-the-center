package dev.digtothecenter.core;

import java.util.ArrayList;
import java.util.List;

/** Плата алтарю за печать: руда своей зоны. Платит вся команда, из рюкзаков и складов. */
public final class Offering {
	public static final int COMMON = 60;
	public static final int RARE = 30;

	private Offering() {
	}

	/** Сколько этой руды нельзя продать: она нужна для ближайшей печати. */
	public static int reserve(Ore ore, int opened) {
		Zone zone = ore.zone();
		return zone.ordinal() != opened ? 0 : ore == zone.common() ? COMMON : RARE;
	}

	public static int total(List<PlayerData> players, Ore ore) {
		return players.stream().mapToInt(p -> p.total(ore)).sum();
	}

	public static boolean ready(List<PlayerData> players, Zone zone) {
		return total(players, zone.common()) >= COMMON && total(players, zone.rare()) >= RARE;
	}

	/** Списывает плату по очереди с игроков; возвращает их новые данные в том же порядке. */
	public static List<PlayerData> pay(List<PlayerData> players, Zone zone) {
		List<PlayerData> result = new ArrayList<>(players);
		take(result, zone.common(), COMMON);
		take(result, zone.rare(), RARE);
		return result;
	}

	private static void take(List<PlayerData> players, Ore ore, int left) {
		for (int i = 0; i < players.size() && left > 0; i++) {
			int part = Math.min(left, players.get(i).total(ore));
			if (part > 0) {
				players.set(i, players.get(i).spend(ore, part));
				left -= part;
			}
		}
	}
}
