package dev.aurora.client.atmosphere;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Guards the shared day curves: the dawn band and the night factor. */
class DayCurveTest {
	@Test
	void theBandPeaksAtItsCentre() {
		assertEquals(1.0F, DayCurve.band(DayCurve.SUNSET, DayCurve.SUNSET, 1600.0F), 1.0E-6F);
		assertEquals(1.0F, DayCurve.band(DayCurve.SUNRISE, DayCurve.SUNRISE, 1600.0F), 1.0E-6F);
	}

	@Test
	void theBandIsZeroOutsideItsHalfWidth() {
		assertEquals(0.0F, DayCurve.band(6000L, DayCurve.SUNSET, 1600.0F), 1.0E-6F);
		assertEquals(0.0F, DayCurve.band(DayCurve.SUNSET + 1600L, DayCurve.SUNSET, 1600.0F), 1.0E-6F);
	}

	@Test
	void aNonPositiveHalfWidthIsZero() {
		assertEquals(0.0F, DayCurve.band(DayCurve.SUNSET, DayCurve.SUNSET, 0.0F), 1.0E-6F);
		assertEquals(0.0F, DayCurve.band(DayCurve.SUNSET, DayCurve.SUNSET, -5.0F), 1.0E-6F);
	}

	@Test
	void nightPeaksAtMidnightAndIsZeroByDay() {
		assertEquals(1.0F, DayCurve.night(DayCurve.MIDNIGHT), 1.0E-6F);
		assertEquals(0.0F, DayCurve.night(6000L), 1.0E-6F);
		assertEquals(0.0F, DayCurve.night(12000L), 1.0E-6F);
		assertEquals(0.0F, DayCurve.night(DayCurve.SUNSET), 1.0E-6F);
		assertEquals(0.0F, DayCurve.night(DayCurve.SUNRISE), 1.0E-6F);
	}

	@Test
	void nightIsMonotonicFromSunsetToMidnight() {
		float previous = 0.0F;

		for (long time = DayCurve.SUNSET; time <= DayCurve.MIDNIGHT; time += 100L) {
			float value = DayCurve.night(time);
			assertTrue(value >= previous, "night(" + time + ") fell below the previous tick");
			previous = value;
		}
	}

	@Test
	void nightStaysInsideZeroAndOne() {
		for (long time = 0L; time < 24000L; time++) {
			float value = DayCurve.night(time);
			assertTrue(value >= 0.0F && value <= 1.0F, "night(" + time + ") = " + value);
		}
	}

	@Test
	void theCurvesWrapAroundMidnight() {
		assertEquals(DayCurve.night(DayCurve.MIDNIGHT), DayCurve.night(DayCurve.MIDNIGHT + 24000L), 1.0E-6F);
		assertEquals(DayCurve.night(DayCurve.MIDNIGHT), DayCurve.night(-6000L), 1.0E-6F);
		assertEquals(DayCurve.band(0L, DayCurve.SUNSET, 1600.0F),
			DayCurve.band(24000L, DayCurve.SUNSET, 1600.0F), 1.0E-6F);
	}
}
