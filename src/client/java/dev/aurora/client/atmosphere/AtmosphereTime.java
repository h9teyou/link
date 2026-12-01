package dev.aurora.client.atmosphere;

/**
 * Resolves the day time the atmosphere draws for.
 *
 * <p>Two things can move the clock: the level itself and the time-changer
 * feature, which pins the sky to a preset. The fog and the aurora must agree on
 * the answer, or a locked clock would show a dawn in one and midnight in the
 * other. This is the one place that decides, and it wraps with
 * {@link Math#floorMod} because a negative or day-spanning time is legal.</p>
 *
 * <p>Pure maths; the feature flag is passed in so this class does not reach
 * back into the client root and stays testable.</p>
 */
public final class AtmosphereTime {
	/** Ticks in a Minecraft day. */
	public static final long TICKS_PER_DAY = 24000L;

	private AtmosphereTime() {
	}

	/** Wraps any day time into 0..23999. */
	public static long ticks(long dayTime) {
		return Math.floorMod(dayTime, TICKS_PER_DAY);
	}

	/**
	 * The day time every atmosphere effect should use.
	 *
	 * @param dayTime      {@code Level#getDayTime()}
	 * @param timeChangerOn whether the time-changer feature is on
	 * @param presetTime   the preset's tick value, ignored when the changer is off
	 */
	public static long resolve(long dayTime, boolean timeChangerOn, int presetTime) {
		return timeChangerOn ? ticks(presetTime) : ticks(dayTime);
	}
}
