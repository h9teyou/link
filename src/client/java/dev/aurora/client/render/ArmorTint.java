package dev.aurora.client.render;

import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureIds;

/**
 * Carries the hit-colour tint into equipment rendering.
 *
 * <p>Equipment layers are rendered deep inside {@code LivingEntityRenderer#render}
 * and the layer colour is chosen in a private static helper, so there is no
 * argument to thread the tint through. This class holds the "is the current
 * render a hurt entity" flag for the duration of that call. The mixins push at
 * the head and pop at every return; a depth counter keeps nested renders safe.</p>
 *
 * <p>The armour has to be tinted here because the hurt overlay texture is only
 * sampled by the entity's own model shader: armour is drawn with a separate
 * render type that ignores it, which is why armoured mobs keep their armour
 * colour in vanilla. Recolouring the layer colour is the smallest hook that
 * makes armour match the body.</p>
 *
 * <p>All methods run on the render thread and read no state that the render
 * thread does not already own.</p>
 */
public final class ArmorTint {
	/** Vanilla's "this layer has no colour" sentinel. */
	private static final int NO_LAYER_COLOR = -1;

	private static int depth;
	private static boolean active;
	private static int tint;
	private static float strength;

	private ArmorTint() {
	}

	public static void push(boolean hurt) {
		if (depth == 0) {
			active = false;
			AuroraConfig config = AuroraClient.configOrNull();

			if (hurt && AuroraClient.isFeatureEnabled(FeatureIds.HIT_COLOR)
					&& config != null && config.hitColor.tintArmor) {
				active = true;
				tint = config.hitColor.color & 0x00FFFFFF;
				strength = config.hitColor.strength;
			}
		}

		depth++;
	}

	public static void pop() {
		if (depth == 0) {
			return;
		}

		depth--;

		if (depth == 0) {
			active = false;
		}
	}

	/**
	 * Blends a layer colour towards the hit tint by the configured strength.
	 *
	 * <p>{@code -1} is vanilla's "no layer colour" sentinel, which means the
	 * layer is drawn at full texture colour. Treating it as white is what lets
	 * iron and diamond armour take the flash at all; the alpha byte is kept so a
	 * translucent layer stays translucent. The blend uses the same amount as the
	 * overlay texture, so body and armour reach the colour together.</p>
	 */
	public static int apply(int color) {
		if (!active) {
			return color;
		}

		int base = color == NO_LAYER_COLOR ? 0xFFFFFFFF : color;
		int alpha = base >>> 24;
		int red = blend((base >>> 16) & 0xFF, tint >>> 16 & 0xFF);
		int green = blend((base >>> 8) & 0xFF, tint >>> 8 & 0xFF);
		int blue = blend(base & 0xFF, tint & 0xFF);
		return (alpha << 24) | (red << 16) | (green << 8) | blue;
	}

	/** Lerp from the layer channel to the same channel multiplied by the tint. */
	private static int blend(int channel, int tintChannel) {
		int tinted = channel * tintChannel / 255;
		return Math.round(channel + (tinted - channel) * strength);
	}
}
