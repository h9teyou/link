package dev.aurora.client.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Guards the inversion between the chosen strength and the overlay alpha byte. */
class OverlayTintTest {
	@Test
	void disabledRestoresTheVanillaHurtPixel() {
		assertEquals(OverlayTint.VANILLA_HURT, OverlayTint.pixel(false, 0x123456, 1.0F));
	}

	@Test
	void fullStrengthClearsTheAlphaByte() {
		int pixel = OverlayTint.pixel(true, 0xE5484D, 1.0F);
		assertEquals(0, pixel >>> 24);
		assertEquals(0xE5484D, pixel & 0x00FFFFFF);
	}

	@Test
	void zeroStrengthLeavesTheBodyUntinted() {
		assertEquals(255, OverlayTint.pixel(true, 0xE5484D, 0.0F) >>> 24);
	}

	@Test
	void strengthIsClamped() {
		assertEquals(0, OverlayTint.pixel(true, 0x000000, 2.0F) >>> 24);
		assertEquals(255, OverlayTint.pixel(true, 0x000000, -1.0F) >>> 24);
	}

	@Test
	void onlyTheRgbBitsSurvive() {
		// The picker hands over 0xAARRGGBB; its alpha must not leak into the
		// overlay, whose alpha byte is owned by the strength.
		assertEquals(0x123456, OverlayTint.pixel(true, 0xFF123456, 0.5F) & 0x00FFFFFF);
	}
}
