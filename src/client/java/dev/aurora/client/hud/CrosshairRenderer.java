package dev.aurora.client.hud;

import dev.aurora.client.config.AuroraConfig;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Rasterises and draws the custom crosshair.
 *
 * <p>A shape is evaluated once into a boolean grid whenever the style, size or
 * thickness changes; the frame path only walks horizontal runs and emits
 * {@code fill} calls. Nine shapes therefore share one tiny code path and one
 * cache, and a colour change never rebuilds the mask.</p>
 */
public final class CrosshairRenderer {
	private static final int OUTLINE_COLOR = 0xA0000000;

	private static int cachedSignature = Integer.MIN_VALUE;
	private static int cachedRadius;
	private static boolean[] cachedMask;
	private static boolean[] cachedOutline;

	private CrosshairRenderer() {
	}

	public static void render(GuiGraphics graphics, AuroraConfig.Hud settings, int width, int height) {
		int signature = signature(settings);

		if (signature != cachedSignature) {
			build(settings);
			cachedSignature = signature;
		}

		int centerX = width / 2;
		int centerY = height / 2;
		float scale = settings.crosshairScale;

		if (settings.crosshairOutline && cachedOutline != null) {
			drawMask(graphics, cachedOutline, cachedRadius, centerX, centerY, scale, OUTLINE_COLOR);
		}

		drawMask(graphics, cachedMask, cachedRadius, centerX, centerY, scale, settings.crosshairColor);
	}

	private static int signature(AuroraConfig.Hud settings) {
		int signature = settings.crosshairStyle.ordinal();
		signature = signature * 31 + settings.crosshairLength;
		signature = signature * 31 + settings.crosshairGap;
		signature = signature * 31 + settings.crosshairThickness;
		signature = signature * 31 + (settings.crosshairOutline ? 1 : 0);
		return signature;
	}

	private static void build(AuroraConfig.Hud settings) {
		int radius = Math.max(5, settings.crosshairGap + settings.crosshairLength
			+ settings.crosshairThickness + 2);
		int size = radius * 2 + 1;
		boolean[] mask = new boolean[size * size];

		float thickness = Math.max(1.0F, settings.crosshairThickness);
		float half = Math.max(0.5F, thickness / 2.0F);
		float ringRadius = settings.crosshairGap + settings.crosshairLength;
		float[] polygon = polygon(settings.crosshairStyle, ringRadius);
		boolean closed = settings.crosshairStyle == AuroraConfig.CrosshairStyle.TRIANGLE
			|| settings.crosshairStyle == AuroraConfig.CrosshairStyle.STAR;

		for (int gridY = -radius; gridY <= radius; gridY++) {
			for (int gridX = -radius; gridX <= radius; gridX++) {
				boolean on = polygon != null
					? distanceToPolyline(gridX, gridY, polygon, closed) <= half
					: contains(settings.crosshairStyle, gridX, gridY, thickness, half, settings.crosshairGap,
						settings.crosshairLength, ringRadius);

				if (on) {
					mask[(gridY + radius) * size + (gridX + radius)] = true;
				}
			}
		}

		cachedRadius = radius;
		cachedMask = mask;
		cachedOutline = settings.crosshairOutline ? dilate(mask, size) : null;
	}

	private static boolean contains(AuroraConfig.CrosshairStyle style, float x, float y, float thickness, float half,
			int gap, int length, float ringRadius) {
		float absX = Math.abs(x);
		float absY = Math.abs(y);
		boolean cross = (absX <= half && absY >= gap && absY <= gap + length)
			|| (absY <= half && absX >= gap && absX <= gap + length);
		float dotRadius = Math.max(1.1F, thickness * 0.9F);
		boolean dot = x * x + y * y <= dotRadius * dotRadius;

		return switch (style) {
			case CROSS -> cross;
			case CROSS_DOT -> cross || dot;
			case DOT -> dot;
			case CIRCLE -> Math.abs(Math.sqrt(x * x + y * y) - ringRadius) <= half;
			case SQUARE -> Math.abs(Math.max(absX, absY) - ringRadius) <= half;
			case DIAMOND -> Math.abs(absX + absY - ringRadius) <= Math.max(0.7F, thickness * 0.7F);
			default -> false;
		};
	}

	private static float[] polygon(AuroraConfig.CrosshairStyle style, float radius) {
		return switch (style) {
			case TRIANGLE -> new float[] {
				0.0F, -radius,
				-radius * 0.87F, radius * 0.62F,
				radius * 0.87F, radius * 0.62F
			};
			case ARROW -> new float[] {
				-radius, radius * 0.35F,
				0.0F, -radius * 0.85F,
				radius, radius * 0.35F
			};
			case STAR -> {
				float[] points = new float[20];

				for (int index = 0; index < 10; index++) {
					double angle = -Math.PI / 2.0D + index * Math.PI / 5.0D;
					float length = index % 2 == 0 ? radius : radius * 0.45F;
					points[index * 2] = (float) (Math.cos(angle) * length);
					points[index * 2 + 1] = (float) (Math.sin(angle) * length);
				}

				yield points;
			}
			default -> null;
		};
	}

	private static float distanceToPolyline(float x, float y, float[] points, boolean closed) {
		float best = Float.MAX_VALUE;
		int segments = points.length / 2 - 1;

		for (int index = 0; index < segments; index++) {
			best = Math.min(best, distanceToSegment(x, y,
				points[index * 2], points[index * 2 + 1],
				points[index * 2 + 2], points[index * 2 + 3]));
		}

		if (closed) {
			best = Math.min(best, distanceToSegment(x, y,
				points[points.length - 2], points[points.length - 1], points[0], points[1]));
		}

		return best;
	}

	private static float distanceToSegment(float x, float y, float ax, float ay, float bx, float by) {
		float dx = bx - ax;
		float dy = by - ay;
		float lengthSquared = dx * dx + dy * dy;
		float t = lengthSquared <= 0.0001F ? 0.0F : ((x - ax) * dx + (y - ay) * dy) / lengthSquared;
		t = Math.max(0.0F, Math.min(1.0F, t));
		float closestX = ax + t * dx;
		float closestY = ay + t * dy;
		float offsetX = x - closestX;
		float offsetY = y - closestY;
		return (float) Math.sqrt(offsetX * offsetX + offsetY * offsetY);
	}

	private static boolean[] dilate(boolean[] source, int size) {
		boolean[] result = new boolean[source.length];

		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++) {
				int index = y * size + x;

				if (source[index]) {
					result[index] = true;
					continue;
				}

				for (int offsetY = -1; offsetY <= 1 && !result[index]; offsetY++) {
					for (int offsetX = -1; offsetX <= 1; offsetX++) {
						int neighbourY = y + offsetY;
						int neighbourX = x + offsetX;

						if (neighbourX >= 0 && neighbourX < size && neighbourY >= 0 && neighbourY < size
							&& source[neighbourY * size + neighbourX]) {
							result[index] = true;
							break;
						}
					}
				}
			}
		}

		return result;
	}

	private static void drawMask(GuiGraphics graphics, boolean[] mask, int radius, int centerX, int centerY,
			float scale, int color) {
		int size = radius * 2 + 1;

		for (int row = 0; row < size; row++) {
			int runStart = -1;

			for (int column = 0; column <= size; column++) {
				boolean on = column < size && mask[row * size + column];

				if (on && runStart < 0) {
					runStart = column;
				} else if (!on && runStart >= 0) {
					int left = centerX + Math.round((runStart - radius) * scale);
					int right = centerX + Math.round((column - radius) * scale);
					int top = centerY + Math.round((row - radius) * scale);
					int bottom = centerY + Math.round((row - radius + 1) * scale);

					if (right > left && bottom > top) {
						graphics.fill(left, top, right, bottom, color);
					}

					runStart = -1;
				}
			}
		}
	}
}
