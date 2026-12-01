package dev.aurora.client.atmosphere;

import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * Blends a configured tint into a vanilla sky or cloud colour.
 *
 * <p>Pure maths, kept out of the mixin so it can be unit-tested and so the
 * mixin stays a one-line hook. Both inputs are packed ARGB; the result always
 * carries a full alpha, because the sky and cloud colours are read as RGB and a
 * half-transparent value would only confuse downstream code.</p>
 */
public final class SkyTint {
	private SkyTint() {
	}

	public static int apply(int base, int tint, float strength) {
		float amount = Mth.clamp(strength, 0.0F, 1.0F);

		if (amount <= 0.0F) {
			return base;
		}

		int mixed = ARGB.lerp(amount, base | 0xFF000000, tint | 0xFF000000);
		return mixed | 0xFF000000;
	}
}
