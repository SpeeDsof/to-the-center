import dev.digtothecenter.core.Ability;
import dev.digtothecenter.core.BossFight;
import dev.digtothecenter.core.Combo;
import dev.digtothecenter.core.Cost;
import dev.digtothecenter.core.Forge;
import dev.digtothecenter.core.Format;
import dev.digtothecenter.core.Gear;
import dev.digtothecenter.core.Offering;
import dev.digtothecenter.core.Ore;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Relic;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.Tool;
import dev.digtothecenter.core.Wheel;
import dev.digtothecenter.core.Worldgen;
import dev.digtothecenter.core.Zone;

/** Проверки игровой логики без Minecraft. Запуск: см. README. */
public class CoreTest {
	private static int checks;

	static void check(boolean ok, String what) {
		checks++;
		if (!ok) {
			throw new AssertionError(what);
		}
	}

	public static void main(String[] args) {
		world();
		economy();
		relics();
		boss();
		// плата алтарю: общая на команду, без руды печать не открыть
		for (Zone zone : Zone.values()) {
			var a = PlayerData.NEW.collect(zone.common(), 60).deposit().collect(zone.rare(), 10);
			var b = PlayerData.NEW.collect(zone.rare(), 25);
			check(!Offering.ready(java.util.List.of(a), zone), "одному не хватает");
			check(Offering.ready(java.util.List.of(a, b), zone), "вдвоём хватает");
			var paid = Offering.pay(java.util.List.of(a, b), zone);
			check(paid.get(0).total(zone.common()) == 0 && paid.get(0).total(zone.rare()) == 0, "первый отдал всё");
			check(paid.get(1).total(zone.rare()) == 5, "второй доплатил остаток");
		}
		// запас для печати не продаётся
		var held = PlayerData.NEW.collect(Ore.COAL, 60).deposit().collect(Ore.COAL, 10);
		var kept = Forge.sellAll(held, 0, 0);
		check(kept.ok() && kept.data().total(Ore.COAL) == Offering.COMMON, "запас остался");
		check(Forge.sellAll(held, 0, 1).data().total(Ore.COAL) == 0, "после печати продаётся всё");
		System.out.println("OK, checks: " + checks);
	}

	static void world() {
		check(Zone.values().length == 6 && Ore.values().length == 12, "6 зон по 2 руды");
		for (Zone zone : Zone.values()) {
			check(zone.common().zone() == zone && zone.rare().zone() == zone && zone.rare().value > zone.common().value, "руды зоны");
		}
		check(Shaft.SURFACE_Y - Shaft.FLOOR_ROW > -64, "дно внутри мира");
		check(Shaft.zoneOf(0) == 0 && Shaft.zoneOf(Shaft.ZONE_HEIGHT) == 1 && Shaft.zoneOf(Shaft.ARENA_TOP) == 6, "номера зон");
		check(Shaft.altarRow(0) + 1 == Shaft.sealRow(0), "алтарь стоит на печати");
		check(Shaft.isInside(9, Shaft.yOf(Shaft.ARENA_TOP), 0) && !Shaft.isInside(9, 150, 0)
				&& !Shaft.isInside(0, Shaft.yOf(Shaft.FLOOR_ROW), 0), "границы");
		for (long seed = 0; seed < 200; seed++) {
			for (int z = 0; z < 6; z++) {
				Worldgen.Layout layout = Worldgen.zone(seed, z);
				int shards = 0;
				int common = 0;
				int rare = 0;
				for (Worldgen.Cell[][] row : layout.cells()) {
					for (Worldgen.Cell[] line : row) {
						for (Worldgen.Cell cell : line) {
							shards += cell == Worldgen.Cell.SHARD ? 1 : 0;
							common += cell == Worldgen.Cell.COMMON ? 1 : 0;
							rare += cell == Worldgen.Cell.RARE ? 1 : 0;
						}
					}
				}
				check(shards == 3 && layout.shards().size() == 3, "три осколка");
				for (int[] s : layout.shards()) {
					check(layout.at(s[0], s[1], s[2]) == Worldgen.Cell.SHARD, "осколок на месте");
				}
				check(common > 220 && rare > 90, "руды хватает: " + common + "/" + rare);
			}
		}
	}

	static void economy() {
		PlayerData d = PlayerData.NEW;
		check(d.capacity() == 60 && d.collect(Ore.COAL, 100).bag(Ore.COAL) == 60, "рюкзак");
		d = d.collect(Ore.COAL, 40).deposit().collect(Ore.COAL, 10);
		check(d.stash(Ore.COAL) == 40 && d.bag(Ore.COAL) == 10 && d.total(Ore.COAL) == 50, "склад");
		check(d.spend(Ore.COAL, 30).total(Ore.COAL) == 20 && d.spend(Ore.COAL, 30).bag(Ore.COAL) == 0, "трата из рюкзака и склада");
		check(d.loseHalfBag().bag(Ore.COAL) == 5 && d.loseHalfBag().stash(Ore.COAL) == 40, "смерть не трогает склад");
		Forge.Result sold = Forge.sell(d, 10, Ore.COAL, 6);
		check(sold.ok() && sold.balance() == 210 && sold.data().total(Ore.COAL) == 0, "продажа");
		check(!Forge.sellAll(sold.data(), 0, 6).ok(), "продавать нечего");
		check(!Forge.buyAbility(d, 0, Ability.DYNAMITE).ok(), "нет монет");
		Forge.Result dynamite = Forge.buyAbility(d, 200, Ability.DYNAMITE);
		check(dynamite.ok() && dynamite.balance() == 50 && dynamite.data().total(Ore.COAL) == 35
				&& dynamite.data().ability(Ability.DYNAMITE) == 1, "динамит");
		check(Forge.toolCost(PlayerData.NEW.withTool(4)) == null && !Forge.buyTool(PlayerData.NEW.withTool(4), 1 << 30).ok(), "потолок");
		for (int i = 2; i < Tool.values().length; i++) {
			check(Tool.values()[i].cost.coins() > Tool.values()[i - 1].cost.coins() && Tool.values()[i].speed > Tool.values()[i - 1].speed, "инструменты дорожают");
		}
		for (Gear g : Gear.values()) {
			for (int i = 0; i < g.maxLevel; i++) {
				Cost c = g.cost(i);
				check(c != null && c.coins() > 0 && c.count() > 0 && c.count() <= 60, "цена " + g);
				check(i == 0 || c.coins() > g.cost(i - 1).coins(), "дорожает " + g);
			}
			check(g.cost(g.maxLevel) == null, "максимум " + g);
		}
		int[] counts = new int[11];
		for (int i = 0; i < Wheel.size(); i++) {
			counts[Wheel.multiplier(i)]++;
		}
		check(counts[0] == 35 && counts[2] == 11 && counts[5] == 3 && counts[10] == 1, "колесо");
		check(Format.money(950).equals("950") && Format.money(4_500_000).equals("4.5M"), "формат");
		Combo c = Combo.NONE.hit(10).hit(20);
		check(c.hits() == 2 && c.hit(20 + Combo.WINDOW_TICKS + 1).hits() == 1, "комбо обрывается");
		check(Combo.multiplier(10_000, 2) == 2 && Combo.multiplier(1, 2) == 1, "границы комбо");
	}

	static void relics() {
		java.util.Random random = new java.util.Random(1);
		check(Relic.values().length <= 63, "биты");
		PlayerData d = PlayerData.NEW.addPick(random);
		check(d.picks() == 1 && d.offer().size() == 3 && d.offer().stream().distinct().count() == 3, "три карточки");
		int chosen = d.offer().get(1);
		d = d.pick(1, random);
		check(d.has(Relic.values()[chosen]) && d.picks() == 0 && d.offer().isEmpty(), "выбор");
		check(d.pick(0, random).equals(d), "без права выбора ничего");
		for (int i = 0; i < 40; i++) {
			d = d.addPick(random).pick(0, random);
		}
		check(Long.bitCount(d.relics()) == Relic.values().length && d.picks() == 0, "все собраны");
	}

	static void boss() {
		BossFight fight = new BossFight(1);
		check(fight.damage(100) == BossFight.Result.BLOCKED, "щит");
		int shields = 0;
		BossFight.Result result = BossFight.Result.BLOCKED;
		for (int i = 0; i < 1000 && result != BossFight.Result.DEAD; i++) {
			if (fight.shield()) {
				fight.breakShield();
				shields++;
			}
			result = fight.damage(100);
		}
		check(result == BossFight.Result.DEAD && shields == 3, "три фазы");
		check(new BossFight(3).maxHp() > new BossFight(1).maxHp(), "сложность растёт");
	}
}
