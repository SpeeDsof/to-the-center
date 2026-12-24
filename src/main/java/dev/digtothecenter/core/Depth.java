package dev.digtothecenter.core;

public final class Depth {
	/** Высота, принятая за поверхность в обычном мире. */
	public static final int SURFACE_Y = 63;

	private Depth() {
	}

	public static int fromY(double y) {
		return Math.max(0, SURFACE_Y - (int) Math.floor(y));
	}
}
