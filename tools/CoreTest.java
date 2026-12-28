import java.util.List;

import dev.digtothecenter.core.Economy;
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
		check(Shaft.slab(Shaft.SURFACE_Y - Shaft.MINE_ROWS, 5).isEmpty(), "барьер не берётся способностями");

		PlayerData d = PlayerData.NEW;
		check(d.capacity() == 100 && d.multiplier() == 1.0, "старт");
		d = d.store(150, 300);
		check(d.bagCount() == 100 && d.bagValue() == 200, "рюкзак переполнен");
		check(d.store(1, 5).equals(d), "в полный не лезет");
		Economy.Result sold = Economy.sell(d, 10);
		check(sold.ok() && sold.balance() == 210 && sold.data().bagCount() == 0 && sold.data().earned() == 200, "продажа");
		check(!Economy.sell(sold.data(), 210).ok(), "пустой рюкзак");
		check(!Economy.buyUpgrade(PlayerData.NEW, 24, Upgrade.POWER).ok(), "не хватает денег");
		Economy.Result up = Economy.buyUpgrade(PlayerData.NEW, 25, Upgrade.POWER);
		check(up.ok() && up.balance() == 0 && up.data().upgrade(Upgrade.POWER) == 1, "покупка");
		check(!Economy.buyUpgrade(PlayerData.NEW, 1_000_000, Upgrade.SPEED).ok(), "ветка закрыта");
		PlayerData three = PlayerData.NEW.levelUp(Upgrade.POWER).levelUp(Upgrade.POWER).levelUp(Upgrade.POWER);
		check(Economy.buyUpgrade(three, 1000, Upgrade.SPEED).ok(), "ветка открыта");
		check(Economy.buyNextTool(PlayerData.NEW, 150).data().tool() == 1, "инструмент");
		check(!Economy.buyNextTool(PlayerData.NEW.withTool(6), Long.MAX_VALUE).ok(), "последний инструмент");
		check(PlayerData.NEW.mined(1, 50).level() == 2, "уровень");
		double expected = 0;
		for (int i = 0; i < 1000; i++) {
			expected += Economy.wheelMultiplier((i + 0.5) / 1000) / 1000.0;
		}
		check(Math.abs(expected - 0.94) < 1e-9, "отдача колеса");
		check(List.of(0, 2, 5, 10).contains(Economy.wheelMultiplier(0.999999)), "край колеса");
		System.out.println("OK, checks: " + checks);
	}
}
