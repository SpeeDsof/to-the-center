import dev.digtothecenter.core.Cost;
import dev.digtothecenter.core.Forge;
import dev.digtothecenter.core.Gear;
import dev.digtothecenter.core.Offering;
import dev.digtothecenter.core.Ore;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.Worldgen;
import dev.digtothecenter.core.Zone;

/** Что может купить игрок, выкопавший заданную долю каждой зоны. Шахта не восстанавливается. */
public class Balance {
	public static void main(String[] args) {
		for (double share : new double[] {0.25, 0.4, 0.6}) {
			System.out.println("== выкопано " + Math.round(share * 100) + "% каждой зоны ==");
			PlayerData data = PlayerData.NEW;
			long money = 0;
			for (Zone zone : Zone.values()) {
				Worldgen.Layout layout = Worldgen.zone(42, zone.ordinal());
				int common = 0, rare = 0, rock = 0, chests = 0;
				for (var row : layout.cells()) {
					for (var line : row) {
						for (var cell : line) {
							switch (cell) {
								case COMMON -> common++;
								case RARE -> rare++;
								case ROCK -> rock++;
								case CHEST -> chests++;
								default -> {
								}
							}
						}
					}
				}
				// Руду выбирают охотнее, чем пустую породу.
				double ore = Math.min(1, share * 1.5);
				data = data.addEarned(0).deposit();
				for (int left = (int) (common * ore); left > 0; left -= 50) {
					data = data.collect(zone.common(), Math.min(50, left)).deposit();
				}
				for (int left = (int) (rare * ore); left > 0; left -= 50) {
					data = data.collect(zone.rare(), Math.min(50, left)).deposit();
				}
				money += Math.round(rock * share * zone.rockValue * 1.5) + Math.round(chests * share * zone.rockValue * 80);
				// Жадный покупатель: сначала важное, затем прокачка; лишнюю руду продаёт.
				data = data.withSites((1 << (2 * zone.ordinal() + 2)) - 1);
				boolean bought = true;
				while (bought) {
					// берёт самое дешёвое из доступного, лишнюю руду продаёт
					bought = false;
					Gear best = null;
					for (Gear g : Gear.values()) {
						Cost c = g.cost(data.gear(g));
						if (Forge.affordable(data, money, c) && (best == null || c.coins() < best.cost(data.gear(best)).coins())) {
							best = g;
						}
					}
					if (best != null) {
						var r = Forge.buyGear(data, money, best);
						data = r.data();
						money = r.balance();
						bought = true;
					} else {
						for (Ore o : Ore.values()) {
							if (data.total(o) > 90) {
								int extra = data.total(o) - 90;
								money += Forge.price(data, o, extra);
								data = data.spend(o, extra);
								bought = true;
							}
						}
					}
				}
				boolean seal = Offering.ready(java.util.List.of(data), zone);
				data = Offering.pay(java.util.List.of(data), zone).getFirst();
				if (!seal) {
					System.out.println("  на печать не хватило руды");
				}
				StringBuilder gear = new StringBuilder();
				for (Gear g : Gear.values()) {
					gear.append(' ').append(g.id).append('=').append(data.gear(g));
				}
				System.out.printf("%-9s%s money=%d%n", zone.id, gear, money);
			}
		}
	}
}
