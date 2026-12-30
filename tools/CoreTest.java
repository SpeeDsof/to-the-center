import dev.digtothecenter.core.Artifact;
import dev.digtothecenter.core.BossFight;
import dev.digtothecenter.core.Combo;
import dev.digtothecenter.core.Contract;
import dev.digtothecenter.core.Find;
import dev.digtothecenter.core.Skill;
import dev.digtothecenter.core.Economy;
import dev.digtothecenter.core.Format;
import dev.digtothecenter.core.Layer;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.ToolTier;
import dev.digtothecenter.core.Upgrade;

/** Проверки игровой логики без Minecraft. Запуск: см. README. */
public class CoreTest {
	private static int checks;

	static void check(boolean ok, String what) {
		checks++;
		if (!ok) {
			throw new AssertionError(what);
		}
	}

	static void rpg() {
		int[] branchCost = new int[3];
		for (Skill s : Skill.values()) {
			branchCost[s.branch] += s.cost;
			for (Skill p : s.parents()) {
				check(p.branch == s.branch && p.row < s.row, "предок выше в той же ветке");
			}
		}
		check(Skill.values().length == 18 && branchCost[0] == 16 && branchCost[1] == 16 && branchCost[2] == 16, "три равные ветки");
		PlayerData d = PlayerData.NEW.mined(1, 50);
		check(d.skillPoints() == 1 && d.canLearn(Skill.GRIP) && !d.canLearn(Skill.SPARK), "очко за уровень");
		d = d.learn(Skill.GRIP);
		check(d.has(Skill.GRIP) && d.skillPoints() == 0 && d.powerBonus() > 0.19, "навык изучен");
		check(d.forgetSkills().skillPoints() == 1, "сброс навыков");
		check(PlayerData.NEW.addArtifact(Artifact.GOLDEN_IDOL).multiplier() == 1.25, "артефакт");
		for (int i = 0; i < 1000; i++) {
			check(Artifact.drop(i / 1000.0, (i * 7 % 1000) / 1000.0) != Artifact.EARTH_HEART, "сердце только с босса");
		}
		PlayerData reborn = d.withTool(4).withMoney(100).levelUp(Upgrade.INCOME).reborn(1);
		check(reborn.tool() == 0 && reborn.money() == 0 && reborn.has(Skill.GRIP) && reborn.prestige() == 1
				&& reborn.multiplier() > 1.5 && reborn.era() == 1, "перерождение");
		check(PlayerData.NEW.joinEra(3).prestige() == 0, "новичок без бонуса");
		check(Find.roll(0.999, 100) == null && Find.roll(0.0, 0) == Find.CHEST, "находки");
		check(Find.roll(Find.CHEST.chance + Find.CRYSTAL.chance + 0.0001, 0) == Find.OLD_TNT
				|| Find.roll(Find.CHEST.chance + Find.CRYSTAL.chance + 0.0001, 0) == null, "ловушки не с первого ряда");
		for (Contract.Type type : Contract.Type.values()) {
			Contract c = Contract.generate(type, 0, 0);
			check(c.target() > 0 && c.reward() > 0 && !c.done() && c.advance(c.target()).done(), "задание " + type);
		}
		Contract combo = Contract.generate(Contract.Type.COMBO, 0, 0).advance(5).advance(3);
		check(combo.progress() == 5, "комбо берёт лучшее");
		PlayerData withContracts = PlayerData.NEW.withContracts(java.util.List.of(combo), 2);
		check(withContracts.contracts().equals(java.util.List.of(combo)) && withContracts.skillPoints() == 2, "задания сохраняются");

		BossFight fight = new BossFight(1, 0);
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
		check(result == BossFight.Result.DEAD && shields == 3 && fight.hp() == 0, "три фазы");
		check(new BossFight(3, 1).maxHp() > new BossFight(1, 0).maxHp(), "сложность растёт");
	}

	public static void main(String[] args) {
		check(Layer.values().length == 8, "8 слоёв");
		check(Layer.atRow(0) == Layer.DIRT && Layer.atRow(29) == Layer.DIRT && Layer.atRow(30) == Layer.CLAY, "границы слоёв");
		check(Layer.atRow(9999) == Layer.CORE_CRUST, "ниже дна");
		for (int i = 1; i < Layer.values().length; i++) {
			check(Layer.values()[i].value() > Layer.values()[i - 1].value(), "ценность растёт");
		}
		for (int i = 1; i < ToolTier.values().length; i++) {
			check(ToolTier.values()[i].price() > ToolTier.values()[i - 1].price(), "цены инструментов растут");
			check(ToolTier.values()[i].speed() >= ToolTier.values()[i - 1].speed(), "скорость не падает");
		}
		check(Shaft.SURFACE_Y - Shaft.FLOOR_ROW > -64, "дно внутри мира");
		check(Shaft.depthOf(201) == 0 && Shaft.depthOf(200) == 1, "глубина");
		check(Shaft.percent(0) == 0 && Shaft.percent(Shaft.CHAMBER_ROW) == 100 && Shaft.percent(9999) == 100, "проценты");
		Shaft.Pos center = new Shaft.Pos(0, 150, 0);
		check(Shaft.column(center, 1, 1).size() == 9, "3x3");
		check(Shaft.column(new Shaft.Pos(5, 150, 5), 1, 1).size() == 4, "угол обрезан стенами");
		check(Shaft.slab(150, 6).size() == 121 * 6, "орбитальный бур");
		check(Shaft.sphere(center, 1).size() == 7, "сфера");
		check(Shaft.slab(Shaft.SURFACE_Y - Shaft.FLOOR_ROW, 2).isEmpty(), "пол неразрушим");
		check(Shaft.isDestructible(9, Shaft.SURFACE_Y - Shaft.CHAMBER_ROW, 0) && !Shaft.isDestructible(9, 150, 0), "арена шире шахты");
		check(!ToolTier.STICKY_BOMB.digs() && !ToolTier.BLACK_HOLE.digs() && !ToolTier.ORBITAL_DRILL.digs()
				&& ToolTier.PLASMA_CUTTER.digs(), "гаджеты не копают рукой");

		PlayerData d = PlayerData.NEW;
		check(d.capacity() == 150 && d.multiplier() == 1.0, "старт");
		d = d.store(300, 600);
		check(d.bagCount() == 150 && d.bagValue() == 300, "рюкзак переполнен");
		check(d.store(1, 5).equals(d), "в полный не лезет");
		Economy.Result sold = Economy.sell(d, 10);
		check(sold.ok() && sold.balance() == 310 && sold.data().bagCount() == 0 && sold.data().earned() == 300, "продажа");
		check(!Economy.sell(sold.data(), 310).ok(), "пустой рюкзак");
		check(!Economy.buyUpgrade(PlayerData.NEW, 39, Upgrade.POWER).ok(), "не хватает денег");
		Economy.Result up = Economy.buyUpgrade(PlayerData.NEW, 40, Upgrade.POWER);
		check(up.ok() && up.balance() == 0 && up.data().upgrade(Upgrade.POWER) == 1, "покупка");
		check(!Economy.buyUpgrade(PlayerData.NEW, 1_000_000, Upgrade.SPEED).ok(), "ветка закрыта");
		PlayerData three = PlayerData.NEW.levelUp(Upgrade.POWER).levelUp(Upgrade.POWER).levelUp(Upgrade.POWER);
		check(Economy.buyUpgrade(three, 250, Upgrade.SPEED).ok(), "ветка открыта");
		check(Economy.buyNextTool(PlayerData.NEW, 2_500).data().tool() == 1, "инструмент");
		check(!Economy.buyNextTool(PlayerData.NEW.withTool(6), Long.MAX_VALUE).ok(), "последний инструмент");
		check(PlayerData.NEW.mined(1, 50).level() == 2, "уровень");
		int[] counts = new int[11];
		for (int i = 0; i < Economy.wheelSize(); i++) {
			counts[Economy.wheelMultiplier(i)]++;
		}
		check(Economy.wheelSize() == 50 && counts[0] == 35 && counts[2] == 11 && counts[5] == 3 && counts[10] == 1, "секторы колеса");
		check(Layer.STONE.requiredTier() == 1 && Layer.CORE_TIER < Layer.BARRIER_TIER && ToolTier.byIndex(Layer.CORE_TIER).digs(), "пилоны берутся копалкой");
		for (int i = 1; i < Layer.values().length; i++) {
			check(Layer.values()[i].requiredTier() >= Layer.values()[i - 1].requiredTier(), "допуск не падает");
		}
		check(Format.money(950).equals("950") && Format.money(1_999).equals("1.9K") && Format.money(4_500_000).equals("4.5M"), "формат денег");
		check(Format.money(999_999).equals("999.9K") && Format.money(Long.MAX_VALUE).equals("9.2Qi"), "границы формата");
		Combo c = Combo.NONE.hit(10).hit(20);
		check(c.hits() == 2 && c.hit(20 + Combo.WINDOW_TICKS + 1).hits() == 1, "комбо обрывается");
		check(Combo.multiplier(1) == 1.0 && Math.abs(Combo.multiplier(10_000) - 2.0) < 1e-9, "границы комбо");
		rpg();
		System.out.println("OK, checks: " + checks);
	}
}
