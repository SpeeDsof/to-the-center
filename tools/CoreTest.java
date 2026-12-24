import dev.digtothecenter.core.Depth;
import dev.digtothecenter.core.Layer;
import dev.digtothecenter.core.PlayerProgress;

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
		check(Layer.values().length == 14, "14 слоёв");
		for (int i = 1; i < Layer.values().length; i++) {
			Layer prev = Layer.values()[i - 1];
			Layer next = Layer.values()[i];
			check(next.startDepth() > prev.startDepth(), "глубина растёт " + next);
			check(next.temperature() > prev.temperature(), "температура растёт " + next);
			check(next.xpPerBlock() >= prev.xpPerBlock(), "опыт не падает " + next);
			check(Layer.atDepth(next.startDepth()) == next, "начало слоя " + next);
			check(Layer.atDepth(next.startDepth() - 1) == prev, "конец слоя " + prev);
		}
		check(Layer.atDepth(-5) == Layer.SURFACE, "отрицательная глубина");
		check(Depth.fromY(200) == 0, "выше поверхности");
		check(Depth.fromY(63) == 0, "поверхность");
		check(Depth.fromY(-64) == 127, "дно обычного мира");
		check(Depth.fromY(-0.5) == 64, "дробная отрицательная высота");

		PlayerProgress p = PlayerProgress.NEW.addXp(49);
		check(p.level() == 1 && p.xp() == 49, "ниже порога");
		p = p.addXp(1);
		check(p.level() == 2 && p.xp() == 0 && p.upgradePoints() == 1, "ровно порог");
		PlayerProgress many = PlayerProgress.NEW.addXp(50 + 141 + 10);
		check(many.level() == 3 && many.xp() == 10 && many.upgradePoints() == 2, "несколько уровней");
		check(PlayerProgress.NEW.addXp(-100).equals(PlayerProgress.NEW), "отрицательный опыт");
		PlayerProgress max = PlayerProgress.NEW.addXp(Long.MAX_VALUE / 2);
		check(max.level() == PlayerProgress.MAX_LEVEL && max.xp() == 0, "потолок уровня");
		PlayerProgress mined = PlayerProgress.NEW.recordBlock(Layer.DEEP_CAVES);
		check(mined.blocksMined() == 1 && mined.xp() == 3, "блок");
		check(mined.recordDepth(40).recordDepth(10).maxDepth() == 40, "рекорд не уменьшается");
		System.out.println("OK, проверок: " + checks);
	}
}
