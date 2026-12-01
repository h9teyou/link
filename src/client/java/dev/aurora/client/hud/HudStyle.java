package dev.aurora.client.hud;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Shared shape, palette and easing for the Aurora HUD modules.
 *
 * <p>This is deliberately self-contained: the HUD package must not depend on the
 * menu package, but both should read as one product. A module paints one
 * translucent card, puts its text on top and uses the single accent for the
 * value that matters. Shapes are built from {@code fill} spans, so a frame needs
 * no textures, and the banded corners cost a handful of quads.</p>
 *
 * <p>{@link Animation} owns one module's appear animation. It is allocated once
 * per feature and read every frame, which keeps the per-frame path free of
 * temporary objects.</p>
 */
public final class HudStyle {
	/** Card behind every module. Translucent so the world stays readable. */
	public static final int PANEL = 0xB3121A24;
	public static final int PANEL_EDGE = 0x24FFFFFF;
	/** The one hue: values, bars and the active chip. */
	public static final int ACCENT = 0xFF2AABEE;
	public static final int INK = 0xFFFFFFFF;
	/** Secondary labels. */
	public static final int MUTED = 0xFF8A9EB3;
	/** Empty part of a bar. */
	public static final int TRACK = 0x3DFFFFFF;
	/** Background of an inactive key chip. */
	public static final int CHIP = 0x66000000;
	public static final int CHIP_EDGE = 0x2EFFFFFF;
	public static final int INK_ON_ACCENT = 0xFF0E1621;

	public static final int RADIUS = 3;
	public static final int PAD_X = 5;
	public static final int PAD_Y = 3;
	public static final float APPEAR_RATE = 12.0F;

	private HudStyle() {
	}

	public static int fade(int color, float factor) {
		int alpha = Math.round(((color >>> 24) & 0xFF) * Math.max(0.0F, Math.min(1.0F, factor)));
		return (alpha << 24) | (color & 0x00FFFFFF);
	}

	public static int mix(int from, int to, float t) {
		float clamped = Math.max(0.0F, Math.min(1.0F, t));
		int a = (int) (((from >>> 24) & 0xFF) + (((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * clamped);
		int r = (int) (((from >>> 16) & 0xFF) + (((to >>> 16) & 0xFF) - ((from >>> 16) & 0xFF)) * clamped);
		int g = (int) (((from >>> 8) & 0xFF) + (((to >>> 8) & 0xFF) - ((from >>> 8) & 0xFF)) * clamped);
		int b = (int) ((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * clamped);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	/** Frame-rate independent easing towards {@code target}. */
	public static float approach(float current, float target, float rate, float deltaSeconds) {
		float step = 1.0F - (float) Math.exp(-rate * Math.max(0.0F, Math.min(deltaSeconds, 0.1F)));
		return current + (target - current) * step;
	}

	public static void roundRect(GuiGraphics graphics, int x, int y, int width, int height, int radius, int color) {
		if (width <= 0 || height <= 0) {
			return;
		}

		int r = Math.min(radius, Math.min(width / 2, height / 2));

		if (r <= 0) {
			graphics.fill(x, y, x + width, y + height, color);
			return;
		}

		for (int row = 0; row < r; row++) {
			double dy = r - row - 0.5D;
			double span = Math.max(0.0D, (double) r * r - dy * dy);
			int inset = r - (int) Math.round(Math.sqrt(span));
			graphics.fill(x + inset, y + row, x + width - inset, y + row + 1, color);
			graphics.fill(x + inset, y + height - 1 - row, x + width - inset, y + height - row, color);
		}

		graphics.fill(x, y + r, x + width, y + height - r, color);
	}

	/** Card with a hairline rim, the base surface of a module. */
	public static void panel(GuiGraphics graphics, int x, int y, int width, int height, int fill, int edge) {
		roundRect(graphics, x, y, width, height, RADIUS, edge);
		roundRect(graphics, x + 1, y + 1, width - 2, height - 2, Math.max(0, RADIUS - 1), fill);
	}

	/** Horizontal progress bar; {@code fill} is clamped to 0..1. */
	public static void bar(GuiGraphics graphics, int x, int y, int width, int height, float fill, int track, int accent) {
		if (width <= 0 || height <= 0) {
			return;
		}

		roundRect(graphics, x, y, width, height, Math.min(height / 2, 2), track);
		int filled = Math.round(width * Math.max(0.0F, Math.min(1.0F, fill)));

		if (filled > 1) {
			roundRect(graphics, x, y, filled, height, Math.min(height / 2, 2), accent);
		}
	}

	/**
	 * One module's appear amount.
	 *
	 * <p>{@link #next} reads the wall clock instead of a partial tick because the
	 * HUD layer has no frame delta. The value is clamped so a stalled frame slows
	 * the fade instead of jumping it.</p>
	 */
	public static final class Animation {
		private long lastMillis;
		private float value;

		public float next(float target, float rate) {
			long now = Util.getMillis();
			float delta = lastMillis == 0L ? 0.016F : Math.min(0.1F, (now - lastMillis) / 1000.0F);
			lastMillis = now;
			value = approach(value, target, rate, delta);
			return value;
		}

		public float value() {
			return value;
		}

		public void reset() {
			lastMillis = 0L;
			value = 0.0F;
		}
	}
}
