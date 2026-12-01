package dev.aurora.client.render;

/**
 * Pixel values for the hurt overlay texture.
 *
 * <p>The overlay texture is 16×16: rows 0–7 are the red damage flash and rows
 * 8–15 are the white flash. The hurt rows are repainted, never the white ones.
 * The shader mixes the overlay by {@code 1 - alpha}, so a stronger tint needs a
 * <em>lower</em> alpha byte. Keeping the arithmetic here makes it testable
 * without Minecraft classes.</p>
 */
public final class OverlayTint {
	/** Vanilla hurt pixel; also the value a disabled feature restores. */
	public static final int VANILLA_HURT = 0xB2FF0000;

	private OverlayTint() {
	}

	/**
	 * One pixel for the hurt half of the overlay.
	 *
	 * @param enabled  whether the feature is on; off restores vanilla
	 * @param rgb      chosen colour, RGB only
	 * @param strength 0.0–1.0; 1 is the strongest tint
	 */
	public static int pixel(boolean enabled, int rgb, float strength) {
		if (!enabled) {
			return VANILLA_HURT;
		}

		float clamped = Math.max(0.0F, Math.min(1.0F, strength));
		int alpha = Math.round(255.0F * (1.0F - clamped));
		return (alpha << 24) | (rgb & 0x00FFFFFF);
	}
}
