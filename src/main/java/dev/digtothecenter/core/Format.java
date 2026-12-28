package dev.digtothecenter.core;

import java.util.Locale;

public final class Format {
	private static final String[] SUFFIX = {"", "K", "M", "B", "T", "Qa", "Qi"};

	private Format() {
	}

	/** 950, 1.2K, 34.5M. Всегда округляет вниз, чтобы не показать лишних денег. */
	public static String money(long value) {
		if (value < 1000) {
			return Long.toString(Math.max(0, value));
		}
		int i = 0;
		long unit = 1;
		while (i < SUFFIX.length - 1 && value / unit >= 1000) {
			unit *= 1000;
			i++;
		}
		long tenths = value / (unit / 10);
		return String.format(Locale.ROOT, "%d.%d%s", tenths / 10, tenths % 10, SUFFIX[i]);
	}
}
