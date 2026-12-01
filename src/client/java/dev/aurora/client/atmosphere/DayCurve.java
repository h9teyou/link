package dev.aurora.client.atmosphere;

/**
 * The day-time curves the atmosphere shares.
 *
 * <p>{@link #band} is a smoothstep bump centred on a tick and wrapping around
 * midnight; {@link #night} is the same bump centred on midnight, so the aurora
 * fades in exactly as the dawn fog fades out. Both take the resolved day time
 * ({@link AtmosphereTime}), never the raw clock, so a locked time preset drives
 * every effect identically.</p>
 *
 * <p>Pure maths: no Minecraft types, no state, unit-tested.</p>
 */
public final class DayCurve {
	/** Vanilla sunrise: the sun clears the horizon around this tick. */
	public static final long SUNRISE = 23000L;
	/** Vanilla sunset. */
	public static final long SUNSET = 13000L;
	/** Middle of the night. */
	public static final long MIDNIGHT = 18000L;
	/** Half-width of each dawn band in ticks; 1600 is about 80 seconds of game time. */
	public static final float DAWN_HALF_WIDTH = 1600.0F;
	/** Half-width of the night bump; zero at 13000 and 23000, one at 18000. */
	public static final float NIGHT_HALF_WIDTH = 5000.0F;
	private static final long TICKS_PER_DAY = 24000L;

	private DayCurve() {
	}

	/**
	 * 0..1 smoothstep bump for {@code dayTime}, wrapping past midnight.
	 *
	 * @param dayTime   resolved day time, any value
	 * @param center    tick the bump peaks at
	 * @param halfWidth distance to the bump's zero edge; non-positive yields 0
	 */
	public static float band(long dayTime, long center, float halfWidth) {
		if (halfWidth <= 0.0F) {
			return 0.0F;
		}

		long time = Math.floorMod(dayTime, TICKS_PER_DAY);
		float delta = Math.abs(time - center);
		delta = Math.min(delta, TICKS_PER_DAY - delta);
		float t = 1.0F - delta / halfWidth;

		if (t <= 0.0F) {
			return 0.0F;
		}

		return t * t * (3.0F - 2.0F * t);
	}

	/**
	 * 0..1 night factor: 0 from sunrise to sunset, 1 at midnight.
	 *
	 * <p>Defined as {@link #band} at {@link #MIDNIGHT} so it shares the dawn
	 * band's edges: at 13000 and 23000 both curves are zero, and in between the
	 * aurora is the only thing left in the sky.</p>
	 */
	public static float night(long dayTime) {
		return band(dayTime, MIDNIGHT, NIGHT_HALF_WIDTH);
	}
}
