package dev.aurora.client.atmosphere;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Guards the dawn/dusk band, which is the whole feature's maths. */
class DawnFogTest {
	@Test
	void sunriseAndSunsetPeakAtFullStrength() {
		assertEquals(0.6F, DawnFog.strength(DawnFog.SUNRISE, 0.6F), 1.0E-6F);
		assertEquals(0.6F, DawnFog.strength(DawnFog.SUNSET, 0.6F), 1.0E-6F);
	}

	@Test
	void noonAndMidnightAreClear() {
		assertEquals(0.0F, DawnFog.strength(6000L, 1.0F), 1.0E-6F);
		assertEquals(0.0F, DawnFog.strength(18000L, 1.0F), 1.0E-6F);
	}

	@Test
	void theBandIsSymmetricAroundSunrise() {
		for (long offset = 0L; offset <= 2000L; offset += 250L) {
			assertEquals(DawnFog.strength(DawnFog.SUNRISE - offset, 1.0F),
				DawnFog.strength(DawnFog.SUNRISE + offset, 1.0F), 1.0E-6F);
		}
	}

	@Test
	void theBandWrapsPastMidnight() {
		// 24000 is midnight and the start of the next day, so both must agree.
		assertEquals(DawnFog.strength(0L, 1.0F), DawnFog.strength(24000L, 1.0F), 1.0E-6F);
	}

	@Test
	void theBandFallsOffTowardsNoon() {
		float near = DawnFog.strength(DawnFog.SUNRISE + 600L, 1.0F);
		float far = DawnFog.strength(DawnFog.SUNRISE + 1200L, 1.0F);

		assertTrue(near > far);
		assertTrue(far >= 0.0F);
	}

	@Test
	void strengthIsClamped() {
		assertEquals(1.0F, DawnFog.strength(DawnFog.SUNRISE, 2.0F), 1.0E-6F);
		assertEquals(0.0F, DawnFog.strength(DawnFog.SUNRISE, -1.0F), 1.0E-6F);
	}
}
