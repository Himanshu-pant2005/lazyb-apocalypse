package com.lazyb.apocalypse.core;

/** Pure maths for spread and timing. No Minecraft imports, so it is unit-testable. */
public final class InfectionMath {
	public static final long TICKS_PER_DAY = 24000L;

	private InfectionMath() {
	}

	/** Chance per healthy animal per check; grows with each full day since the outbreak started. */
	public static double chance(double initial, double dailyIncrease, double max, long ticksSinceStart) {
		long days = Math.max(0, ticksSinceStart) / TICKS_PER_DAY;
		return Math.max(0, Math.min(max, initial + dailyIncrease * days));
	}

	/** How many animals may be infected at once, given how many eligible animals are loaded. */
	public static int cap(int eligible, double maxPercent, int maxCount) {
		if (eligible <= 0 || maxPercent <= 0 || maxCount <= 0) return 0;
		int byPercent = Math.max(1, (int) Math.floor(eligible * maxPercent / 100.0));
		return Math.min(byPercent, maxCount);
	}

	/**
	 * Ticks to add to the apocalypse calendar. The world clock is used when it moved forward by at most a day
	 * (so sleeping counts); otherwise (eternal night, frozen time, /time set) real game time is used.
	 */
	public static long progress(long clockDelta, long gameDelta) {
		if (clockDelta > 0 && clockDelta <= TICKS_PER_DAY) return clockDelta;
		return Math.max(0, gameDelta);
	}

	public static long delayTicks(double days) {
		return Math.round(days * TICKS_PER_DAY);
	}

	/** Midnight of the day the given clock time falls on. */
	public static long midnightOf(long clockTicks) {
		return clockTicks - Math.floorMod(clockTicks, TICKS_PER_DAY) + 18000L;
	}
}
