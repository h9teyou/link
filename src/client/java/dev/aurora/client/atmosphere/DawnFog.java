package dev.aurora.client.atmosphere;

import net.minecraft.util.Mth;

/**
 * How strongly the warm fog band applies at a given world time.
 *
 * <p>The band peaks at sunrise and sunset and is zero at noon and midnight.
 * World time is used instead of the sun angle because the vanilla sky colour is
 * a non-linear function of the day fraction, so {@code cos(sunAngle)} is not the
 * sun height and would put the peak at the wrong tick. The band is symmetric,
 * because a sunrise and a sunset look the same in the fog.</p>
 *
 * <p>The curve itself lives in {@link DayCurve} so the aurora can share it; this
 * class keeps the dawn-specific strength clamp and its public constants.</p>
 */
public final class DawnFog {
	/** Vanilla sunrise: the sun clears the horizon around this tick. */
	public static final long SUNRISE = DayCurve.SUNRISE;
	/** Vanilla sunset. */
	public static final long SUNSET = DayCurve.SUNSET;
	/** Half-width of each band in ticks; 1600 is about 80 seconds of game time. */
	public static final float HALF_WIDTH = DayCurve.DAWN_HALF_WIDTH;

	private DawnFog() {
	}

	/**
	 * 0..1 blend amount for {@code dayTime}.
	 *
	 * @param dayTime  resolved day time, any value
	 * @param strength configured 0..1 strength; clamped
	 */
	public static float strength(long dayTime, float strength) {
		float amount = Mth.clamp(strength, 0.0F, 1.0F);

		if (amount <= 0.0F) {
			return 0.0F;
		}

		float sunrise = DayCurve.band(dayTime, SUNRISE, HALF_WIDTH);
		float sunset = DayCurve.band(dayTime, SUNSET, HALF_WIDTH);
		return amount * Math.max(sunrise, sunset);
	}
}
