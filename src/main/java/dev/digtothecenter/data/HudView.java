package dev.digtothecenter.data;

/** То, что клиенту нужно сверх личных данных. */
public record HudView(long balance, int teamDepth, int combo, int rushSeconds, int heat, boolean completed) {
	public static final HudView EMPTY = new HudView(0, 0, 0, 0, 0, false);
}
