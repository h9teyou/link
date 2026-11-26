package dev.aurora.client.hud;

import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Replaces the vanilla crosshair with a small, configurable reticle.
 *
 * <p>Rendering is intentionally primitive (axis-aligned fills): it is cheap,
 * resolution-independent, and does not allocate per frame. A future iteration
 * can add outlines, spread and hit-marker animation on top of the same shape
 * primitives.</p>
 */
public final class CrosshairFeature extends Feature {
	public static final String ID = "custom_crosshair";

	private static final int OUTLINE_COLOR = 0xA0000000;

	private AuroraConfig.Hud settings;

	public CrosshairFeature() {
		super(ID, FeatureCategory.HUD, true);
	}

	@Override
	public void applyConfig(AuroraConfig config) {
		this.settings = config.hud;
	}

	public void render(GuiGraphics graphics, int width, int height) {
		if (settings == null) {
			return;
		}

		int centerX = width / 2;
		int centerY = height / 2;
		float scale = settings.crosshairScale;
		int gap = Math.max(0, Math.round(settings.crosshairGap * scale));
		int length = Math.max(1, Math.round(settings.crosshairLength * scale));
		int thickness = Math.max(1, Math.round(settings.crosshairThickness * scale));
		int color = settings.crosshairColor;
		boolean outline = settings.crosshairOutline;

		if (settings.crosshairStyle != AuroraConfig.CrosshairStyle.DOT) {
			int half = thickness / 2;
			int top = centerY - half;
			int bottom = top + thickness;

			drawBar(graphics, centerX - gap - length, top, centerX - gap, bottom, color, outline);
			drawBar(graphics, centerX + gap, top, centerX + gap + length, bottom, color, outline);

			int left = centerX - half;
			int right = left + thickness;

			drawBar(graphics, left, centerY - gap - length, right, centerY - gap, color, outline);
			drawBar(graphics, left, centerY + gap, right, centerY + gap + length, color, outline);
		}

		if (settings.crosshairStyle != AuroraConfig.CrosshairStyle.CROSS) {
			int dot = Math.max(1, thickness);
			int half = dot / 2;
			int left = centerX - half;
			int top = centerY - half;
			int right = left + dot;
			int bottom = top + dot;

			drawBar(graphics, left, top, right, bottom, color, outline);
		}
	}

	private static void drawBar(GuiGraphics graphics, int left, int top, int right, int bottom, int color, boolean outline) {
		if (right <= left || bottom <= top) {
			return;
		}

		if (outline) {
			graphics.fill(left - 1, top - 1, right + 1, bottom + 1, OUTLINE_COLOR);
		}

		graphics.fill(left, top, right, bottom, color);
	}
}
