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
import dev.digtothecenter.core.Vault;
import dev.digtothecenter.core.Site;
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
		check(!Forge.buyGear(d, 0, Gear.POWER).ok(), "нет монет");
		Forge.Result power = Forge.buyGear(d, 200, Gear.POWER);
		check(power.ok() && power.balance() == 80 && power.data().gear(Gear.POWER) == 1, "прокачка");
		sites();
		for (Gear g : Gear.values()) {
			for (int i = 0; i < g.maxLevel; i++) {
				Cost c = g.cost(i);
				check(c != null && c.coins() > 0 && c.count() > 0 && c.count() <= 60, "цена " + g);
				check(i == 0 || c.coins() > g.cost(i - 1).coins(), "дорожает " + g);
			}
			check(g.cost(g.maxLevel) == null, "максимум " + g);
		}
		wheel();
		check(Format.money(950).equals("950") && Format.money(4_500_000).equals("4.5M"), "формат");
		Combo c = Combo.NONE.hit(10).hit(20);
		check(c.hits() == 2 && c.hit(20 + Combo.WINDOW_TICKS + 1).hits() == 1, "комбо обрывается");
		check(Combo.multiplier(10_000, 2) == 2 && Combo.multiplier(1, 2) == 1, "границы комбо");
	}

	static void sites() {
		check(Site.values().length == 12, "12 мест");
		for (int z = 0; z < 6; z++) {
			check(Site.of(z).size() == 2, "по два на зону");
		}
		int all = (1 << Site.values().length) - 1;
		check(Site.tool(0) == 0 && Site.tool(all) == Tool.values().length - 1, "инструменты");
		for (Tool tool : Tool.values()) {
			check(tool == Tool.PICKAXE || java.util.Arrays.stream(Site.values()).filter(x -> x.tool == tool).count() == 1, "кузница " + tool);
		}
		for (Ability a : Ability.values()) {
			check(Site.level(a, all) == Ability.MAX_LEVEL && Site.level(a, 0) == 0, "уровни " + a);
		}
		PlayerData d = PlayerData.NEW.withSites(Site.DRILL_FORGE.bit() | Site.LASER_SHRINE.bit());
		check(d.tool() == Tool.DRILL.ordinal() && d.ability(Ability.LASER) == 1 && d.ability(Ability.DYNAMITE) == 0, "выдача");
		check(PlayerData.NEW.withSites(0).equals(PlayerData.NEW), "пустая маска ничего не меняет");
		for (long seed = 0; seed < 200; seed++) {
			for (int z = 0; z < 6; z++) {
				Worldgen.Layout layout = Worldgen.zone(seed, z);
				check(layout.vaults().size() == 2, "две комнаты");
				for (Vault v : layout.vaults()) {
					check(v.site().zone == z && layout.at(v.row(), v.x(), v.z()) == Worldgen.Cell.SITE, "постамент на месте");
					check(layout.at(v.row() + 1, v.x(), v.z()) == Worldgen.Cell.WALL, "под постаментом пол");
				}
			}
		}
	}

	static void wheel() {
		int sum = 0;
		java.util.Set<Wheel.Prize> seen = new java.util.HashSet<>();
		for (int i = 0; i < Wheel.size(); i++) {
			sum += Wheel.prize(i).multiplier;
			seen.add(Wheel.prize(i));
		}
		check(Wheel.size() == 40 && seen.size() == Wheel.Prize.values().length, "все призы есть на колесе");
		check(sum < Wheel.size(), "монетные сектора в минусе: " + sum);
		for (int i = 0; i < Wheel.size(); i++) {
			Wheel.Prize p = Wheel.award(i, Wheel.MIN_BET);
			check(p != Wheel.Prize.JACKPOT && p != Wheel.Prize.RELIC, "крупное не за копейки");
		}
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
		for (int i = 0; i < 2000 && result != BossFight.Result.DEAD; i++) {
			if (fight.shield()) {
				fight.breakShield();
				shields++;
			}
			result = fight.damage(100);
		}
		check(result == BossFight.Result.DEAD && shields == 3, "три фазы");
		check(new BossFight(3).maxHp() > new BossFight(1).maxHp(), "сложность растёт");
		BossFight hurt = new BossFight(1);
		hurt.breakShield();
		hurt.damage(500);
		hurt.heal(100_000);
		check(hurt.hp() == hurt.maxHp(), "лечение не выше потолка фазы");
	}
}
