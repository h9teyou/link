package dev.aurora.client.atmosphere;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Guards the sky/cloud tint blend, which is the whole feature's maths. */
class SkyTintTest {
	private static final int VANILLA = 0xFF7BA4D8;
	private static final int TINT = 0xFF8A3D22;

	@Test
	void zeroStrengthKeepsTheVanillaColour() {
		assertEquals(VANILLA, SkyTint.apply(VANILLA, TINT, 0.0F));
	}

	@Test
	void fullStrengthReplacesTheColour() {
		assertEquals(TINT | 0xFF000000, SkyTint.apply(VANILLA, TINT, 1.0F));
	}

	@Test
	void halfStrengthSitsBetweenTheTwo() {
		int mixed = SkyTint.apply(VANILLA, TINT, 0.5F);

		assertEquals((0x7B + 0x8A) / 2, (mixed >> 16) & 0xFF);
		assertEquals((0xA4 + 0x3D) / 2, (mixed >> 8) & 0xFF);
		assertEquals((0xD8 + 0x22) / 2, mixed & 0xFF);
	}

	@Test
	void strengthIsClampedAndTheResultIsAlwaysOpaque() {
		assertEquals(TINT | 0xFF000000, SkyTint.apply(VANILLA, TINT, 2.0F));
		assertEquals(VANILLA, SkyTint.apply(VANILLA, TINT, -1.0F));
		assertEquals(0xFF000000, SkyTint.apply(VANILLA, TINT, 1.0F) & 0xFF000000);
	}
}
