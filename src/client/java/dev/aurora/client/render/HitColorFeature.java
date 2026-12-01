package dev.aurora.client.render;

import dev.aurora.Aurora;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import dev.aurora.client.feature.FeatureIds;
import dev.aurora.client.mixin.OverlayTextureAccess;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * Recolours the damage flash on entities.
 *
 * <p>The red half of the vanilla {@link OverlayTexture} is repainted with the
 * chosen colour, so every entity that would flash red flashes the chosen colour
 * instead. Rows 8–15 (the white flash) are untouched. The repaint happens when
 * the feature is toggled, when the config changes, and on a tick only when the
 * displayed pixel actually differs, so the common path is one int compare.</p>
 */
public final class HitColorFeature extends Feature {
	public static final String ID = FeatureIds.HIT_COLOR;

	private static final int HURT_ROWS = 8;
	private static final int WIDTH = 16;

	private AuroraConfig.HitColor settings;
	/** Last pixel written, so a steady config never uploads the texture. */
	private int painted = Integer.MIN_VALUE;
	private boolean failed;

	public HitColorFeature() {
		super(ID, FeatureCategory.POST_PROCESSING, false);
	}

	@Override
	public void applyConfig(AuroraConfig config) {
		this.settings = config.hitColor;
		repaint();
	}

	@Override
	protected void onEnable() {
		repaint();
	}

	@Override
	protected void onDisable() {
		repaint();
	}

	@Override
	public void tick(Minecraft client) {
		// The manager only ticks enabled features, which is exactly when the
		// colour can be wrong; onEnable/onDisable cover the other transitions.
		repaint();
	}

	private void repaint() {
		if (failed || settings == null) {
			return;
		}

		try {
			int pixel = OverlayTint.pixel(isEnabled(), settings.color, settings.strength);

			if (pixel == painted) {
				return;
			}

			Minecraft minecraft = Minecraft.getInstance();

			if (minecraft == null) {
				return;
			}

			GameRenderer renderer = minecraft.gameRenderer;

			if (renderer == null) {
				return;
			}

			OverlayTexture overlay = renderer.overlayTexture();

			if (overlay == null) {
				return;
			}

			DynamicTexture texture = ((OverlayTextureAccess) overlay).aurora$texture();

			if (texture == null) {
				return;
			}

			NativeImage pixels = texture.getPixels();

			if (pixels == null || pixels.getWidth() < WIDTH || pixels.getHeight() < HURT_ROWS) {
				return;
			}

			for (int y = 0; y < HURT_ROWS; y++) {
				for (int x = 0; x < WIDTH; x++) {
					pixels.setPixel(x, y, pixel);
				}
			}

			texture.upload();
			painted = pixel;
		} catch (Throwable throwable) {
			failed = true;
			Aurora.LOGGER.error("Hit color could not repaint the overlay texture; disabling", throwable);
			setEnabled(false);
		}
	}
}
