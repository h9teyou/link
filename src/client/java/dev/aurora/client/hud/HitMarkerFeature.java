package dev.aurora.client.hud;

import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * A short diagonal mark around the crosshair after a successful attack.
 *
 * <p>The timer is driven by the client tick and the fade is computed at render
 * time, so the mark costs four small quads and no allocation. It is drawn as a
 * separate HUD element attached after the crosshair, which means it inherits the
 * vanilla crosshair render condition for free.</p>
 */
public final class HitMarkerFeature extends Feature {
	public static final String ID = "hit_marker";

	private static final int TICK_MILLIS = 50;
	private static final int ARM_START = 5;
	private static final int ARM_LENGTH = 5;
	private static final int ARM_THICKNESS = 2;

	private AuroraConfig.Hud settings;
	private int remainingMs;

	public HitMarkerFeature() {
		super(ID, FeatureCategory.HUD, true);
	}

	@Override
	public void applyConfig(AuroraConfig config) {
		this.settings = config.hud;
	}

	/** Called by the attack mixin; a miss never reaches this method. */
	public void onHit() {
		if (settings != null) {
			remainingMs = settings.hitMarkerDurationMs;
		}
	}

	@Override
	public void tick(Minecraft client) {
		if (remainingMs > 0) {
			remainingMs -= TICK_MILLIS;
		}
	}

	@Override
	protected void onDisable() {
		remainingMs = 0;
	}

	public void render(GuiGraphics graphics, int width, int height) {
		if (remainingMs <= 0 || settings == null) {
			return;
		}

		float fraction = remainingMs / (float) settings.hitMarkerDurationMs;
		int color = withAlpha(settings.hitMarkerColor, fraction);
		int centerX = width / 2;
		int centerY = height / 2;

		for (int step = 0; step < ARM_LENGTH; step++) {
			int offset = ARM_START + step;
			int left = centerX - offset - ARM_THICKNESS;
			int right = centerX + offset;
			int top = centerY - offset - ARM_THICKNESS;
			int bottom = centerY + offset;

			graphics.fill(right, bottom, right + ARM_THICKNESS, bottom + ARM_THICKNESS, color);
			graphics.fill(left, bottom, left + ARM_THICKNESS, bottom + ARM_THICKNESS, color);
			graphics.fill(right, top, right + ARM_THICKNESS, top + ARM_THICKNESS, color);
			graphics.fill(left, top, left + ARM_THICKNESS, top + ARM_THICKNESS, color);
		}
	}

	private static int withAlpha(int argb, float fraction) {
		int alpha = (int) (((argb >>> 24) & 0xFF) * Math.max(0.0F, Math.min(1.0F, fraction)));
		return (alpha << 24) | (argb & 0x00FFFFFF);
	}
}
