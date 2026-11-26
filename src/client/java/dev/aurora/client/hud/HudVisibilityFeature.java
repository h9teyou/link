package dev.aurora.client.hud;

import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;

/**
 * Hides individual vanilla HUD elements.
 *
 * <p>Implemented through {@code HudElementRegistry.replaceElement}: the
 * replacement simply skips the vanilla render when the row is off. The element
 * keeps its vanilla render condition, so F1, spectator mode and third person
 * still hide it regardless of this feature.</p>
 */
public final class HudVisibilityFeature extends Feature {
	public static final String ID = "hud_visibility";

	private AuroraConfig.HudVisibility settings;

	public HudVisibilityFeature() {
		super(ID, FeatureCategory.HUD, false);
	}

	@Override
	public void applyConfig(AuroraConfig config) {
		this.settings = config.hudVisibility;
	}

	public boolean isVisible(HudRow row) {
		if (!isEnabled() || settings == null) {
			return true;
		}

		return row.isVisible(settings);
	}
}
