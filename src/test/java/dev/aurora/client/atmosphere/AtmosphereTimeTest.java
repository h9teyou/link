package dev.aurora.client.atmosphere;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Guards the one place that decides which day time the atmosphere draws for. */
class AtmosphereTimeTest {
	@Test
	void ticksWrapAnyDayTime() {
		assertEquals(0L, AtmosphereTime.ticks(0L));
		assertEquals(0L, AtmosphereTime.ticks(24000L));
		assertEquals(23999L, AtmosphereTime.ticks(-1L));
		assertEquals(18000L, AtmosphereTime.ticks(-6000L));
	}

	@Test
	void theLevelClockIsUsedWhenTheChangerIsOff() {
		assertEquals(1000L, AtmosphereTime.resolve(1000L, false, 18000));
		assertEquals(23999L, AtmosphereTime.resolve(-1L, false, 18000));
	}

	@Test
	void thePresetWinsWhenTheChangerIsOn() {
		assertEquals(18000L, AtmosphereTime.resolve(1000L, true, 18000));
		assertEquals(0L, AtmosphereTime.resolve(1000L, true, 24000));
	}
}
