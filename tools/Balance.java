import dev.digtothecenter.core.Economy;
import dev.digtothecenter.core.Layer;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.ToolTier;
import dev.digtothecenter.core.Upgrade;

/** Грубая оценка времени прохождения одним игроком: копает всё доступное, обновляет шахту и повторяет. */
public class Balance {
	public static void main(String[] args) {
		PlayerData data = PlayerData.NEW;
		long money = 0;
		double seconds = 0;
		int clears = 0;
		double tierStart = 0;
		while (data.tool() < ToolTier.values().length - 1) {
			ToolTier tool = ToolTier.byIndex(data.tool());
			for (int row = 0; row < Shaft.MINE_ROWS && Layer.atRow(row).requiredTier() <= data.tool(); row++) {
				Layer layer = Layer.atRow(row);
				double blocks = 121;
				double ticks = Math.max(1, Math.ceil(layer.hardness() * 30 / (tool.speed() * (1 + data.powerBonus()))));
				double perHit = tool == ToolTier.SCOOP ? 1 : 6; // 3x3 с учётом краёв и повторов
				seconds += blocks / perHit * (ticks / 20 + 0.35);
				double value = blocks * layer.value() * (0.96 + 0.04 * Layer.ORE_VALUE) * (1 + 4 * data.luckChance());
				long gain = Math.round(value * data.multiplier() * 1.4);
				money += gain;
				seconds += 15 * value / layer.value() / data.capacity(); // походы к приёмщику
				data = data.mined((long) blocks, (long) blocks * (layer.ordinal() + 1));

				long nextTool = ToolTier.byIndex(data.tool() + 1).price();
				for (Upgrade u : new Upgrade[] {Upgrade.BACKPACK, Upgrade.POWER, Upgrade.INCOME}) {
					if (data.upgrade(u) < u.maxLevel() && u.price(data.upgrade(u)) < nextTool / 8) {
						var r = Economy.buyUpgrade(data, money, u);
						data = r.data();
						money = r.balance();
					}
				}
				var r = Economy.buyNextTool(data, money);
				if (r.ok()) {
					data = r.data();
					money = r.balance();
					System.out.printf("tier %d after %.0f min (+%.0f), shaft refreshes %d%n",
							data.tool() + 1, seconds / 60, (seconds - tierStart) / 60, clears);
					tierStart = seconds;
					break;
				}
			}
			clears++;
			seconds += 20;
			if (clears > 2000) {
				throw new AssertionError("dead end");
			}
		}
	}
}
