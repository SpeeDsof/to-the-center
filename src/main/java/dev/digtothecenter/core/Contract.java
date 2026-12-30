package dev.digtothecenter.core;

/** Задание старателя. Выполнилось — сразу награда деньгами и очком навыка. */
public record Contract(Type type, long target, long progress, long reward) {
	public static final int SLOTS = 3;

	public enum Type {
		BLOCKS, ORES, FINDS, SELL, COMBO;

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	public boolean done() {
		return progress >= target;
	}

	/** Для COMBO важна лучшая серия, остальное накапливается. */
	public Contract advance(long amount) {
		long next = type == Type.COMBO ? Math.max(progress, amount) : progress + amount;
		return new Contract(type, target, Math.min(target, next), reward);
	}

	/** serial растёт с каждым выданным заданием: цели постепенно тяжелеют. */
	public static Contract generate(Type type, int serial, int toolTier) {
		Layer layer = Layer.DIRT;
		for (Layer l : Layer.values()) {
			if (l.requiredTier() <= toolTier) {
				layer = l;
			}
		}
		int step = Math.min(10, serial / 3);
		long base = layer.value();
		return switch (type) {
			case BLOCKS -> new Contract(type, 150 + 100L * step, 0, base * 200);
			case ORES -> new Contract(type, 8 + 4L * step, 0, base * 260);
			case FINDS -> new Contract(type, 2 + step / 3, 0, base * 320);
			case SELL -> new Contract(type, base * (300 + 100L * step), 0, base * 180);
			case COMBO -> new Contract(type, 20 + 10L * step, 0, base * 150);
		};
	}
}
