import dev.digtothecenter.core.Economy;
import dev.digtothecenter.core.Layer;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.Skill;
import dev.digtothecenter.core.ToolTier;
import dev.digtothecenter.core.Upgrade;

/**
 * Оценка времени прохождения одним опытным игроком: лифтом на самый дорогой доступный слой,
 * копать им же, способности по перезарядке, наверх продавать при полном рюкзаке.
 */
public class Balance {
	/** Сколько блоков реально снимает один удар или применение, с учётом краёв и воздуха. */
	private static final double[] BLOCKS_PER_USE = {1, 6, 7, 25, 55, 180, 360};

	public static void main(String[] args) {
		PlayerData data = PlayerData.NEW;
		long money = 0;
		double seconds = 0;
		double tierStart = 0;
		double done = 0;
		while (data.tool() < ToolTier.values().length - 1) {
			ToolTier tool = ToolTier.byIndex(data.tool());
			Layer layer = Layer.DIRT;
			for (Layer l : Layer.values()) {
				if (l.requiredTier() <= data.tool()) {
					layer = l;
				}
			}
			double blocks = 200; // порция
			double perUse = BLOCKS_PER_USE[data.tool()];
			double useSeconds = tool.cooldownTicks() > 0 ? tool.cooldownTicks() / 20.0 + 1.0
					: Math.max(1, Math.ceil(layer.hardness() * 30 / (tool.speed() * (1 + data.powerBonus())))) / 20 + 0.35;
			seconds += blocks / perUse * useSeconds * (tool.cooldownTicks() > 0 ? data.cooldownFactor() : 1);
			double value = blocks * layer.value() * (0.96 + 0.04 * Layer.ORE_VALUE) * (1 + 4 * data.luckChance());
			money += Math.round(value * data.multiplier() * 1.5); // комбо и лихорадка
			// сундуки и кристаллы из находок
			money += Math.round(blocks * layer.value() * (0.003 * 120 + 0.006 * 30) * data.multiplier());
			boolean direct = tool == ToolTier.BLACK_HOLE || tool == ToolTier.ORBITAL_DRILL;
			if (!direct) {
				seconds += 20 * blocks / data.capacity(); // подъём, продажа, лифт
			}
			data = data.mined((long) blocks, (long) blocks * (layer.ordinal() + 1));
			// задания: примерно одно на 400 блоков
			done += blocks / 400;
			while (done >= 1) {
				done--;
				money += layer.value() * 220L;
				data = data.withContracts(data.contracts(), data.contractsDone() + 1);
			}
			for (Skill s : new Skill[] {Skill.BARGAIN, Skill.GRIP, Skill.POCKETS, Skill.COOLDOWN, Skill.AUTO_SELL, Skill.TYCOON}) {
				data = data.learn(s);
			}

			long nextTool = ToolTier.byIndex(data.tool() + 1).price();
			for (Upgrade u : new Upgrade[] {Upgrade.BACKPACK, Upgrade.POWER, Upgrade.INCOME}) {
				if (data.upgrade(u) < u.maxLevel() && u.price(data.upgrade(u)) < nextTool / 6) {
					var r = Economy.buyUpgrade(data, money, u);
					data = r.data();
					money = r.balance();
				}
			}
			var r = Economy.buyNextTool(data, money);
			if (r.ok()) {
				data = r.data();
				money = r.balance();
				System.out.printf("tier %d after %.1f min (+%.1f)%n", data.tool() + 1, seconds / 60, (seconds - tierStart) / 60);
				tierStart = seconds;
			}
			if (seconds > 100_000) {
				throw new AssertionError("dead end");
			}
		}
	}
}
