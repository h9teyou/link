package dev.aurora.client.hud;

import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Replaces the vanilla crosshair with a configurable reticle.
 *
 * <p>Shapes are rasterised into a small mask when the settings change and then
 * blitted as horizontal runs, so drawing costs a handful of fills per frame and
 * allocates nothing. That is what makes nine shapes affordable without a
 * texture per style.</p>
 */
public final class CrosshairFeature extends Feature {
	public static final String ID = "custom_crosshair";

	private AuroraConfig.Hud settings;

	public CrosshairFeature() {
		super(ID, FeatureCategory.HUD, true);
	}

	@Override
	public void applyConfig(AuroraConfig config) {
		this.settings = config.hud;
	}

	public void render(GuiGraphics graphics, int width, int height) {
		if (settings != null) {
			CrosshairRenderer.render(graphics, settings, width, height);
		}
	}
}
