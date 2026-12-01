package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Small drawing toolkit for the Aurora menu.
 *
 * <p>Everything is built from {@code fill} spans, so a frame needs no textures
 * and no shaders. Two paths share the same entry points:</p>
 *
 * <ul>
 *   <li>Small radii use one band per distinct integer inset. A 6 px corner
 *       costs six quads and the steps are shorter than the shape.</li>
 *   <li>Large radii are drawn in half-pixel space: the pose is scaled by 0.5,
 *       the arc is sampled every half GUI pixel and the outermost cell of each
 *       band is blended with the coverage it actually has. That is what stops
 *       the window corners from looking like a staircase.</li>
 * </ul>
 *
 * <p>Both paths reuse the "narrowest band first, full remaining height"
 * trick, so a band covers the rows below it and the whole rounded rect stays
 * at a few dozen quads instead of one per pixel row.</p>
 */
public final class Draw {
	/** Largest radius covered by the inset table; larger radii are clamped. */
	private static final int MAX_RADIUS = 32;

	/** Radii at or above this use the half-pixel path; below it the steps are too short to see. */
	private static final int AA_MIN_RADIUS = 7;

	/** Same idea for circles, where the shape is small to begin with. */
	private static final int CIRCLE_AA_MIN_RADIUS = 4;

	/** {@code INSETS[r][row]} is the horizontal inset of corner row {@code row}. */
	private static final int[][] INSETS = buildInsets();

	/**
	 * Nested scissor rectangles, four ints per level. A fixed array keeps the
	 * card reveal from allocating an int[] every frame; the menu never nests
	 * deeper than the content viewport plus one card body.
	 */
	private static final int SCISSOR_LEVELS = 64;
	private static final int[] SCISSORS = new int[SCISSOR_LEVELS * 4];
	private static int scissorDepth;

	private Draw() {
	}

	private static int[][] buildInsets() {
		int[][] table = new int[MAX_RADIUS + 1][];

		for (int radius = 1; radius <= MAX_RADIUS; radius++) {
			int[] rows = new int[radius];

			for (int row = 0; row < radius; row++) {
				rows[row] = cornerInset(radius, row);
			}

			table[radius] = rows;
		}

		return table;
	}

	public static int argb(int alpha, int red, int green, int blue) {
		return (alpha << 24) | (red << 16) | (green << 8) | blue;
	}

	public static int alpha(int color, int alpha) {
		return (alpha << 24) | (color & 0x00FFFFFF);
	}

	/** Multiplies a colour's alpha, for fading a whole shape without retinting it. */
	public static int fade(int color, float factor) {
		int a = Math.round(((color >>> 24) & 0xFF) * Math.max(0.0F, Math.min(1.0F, factor)));
		return (a << 24) | (color & 0x00FFFFFF);
	}

	public static int mix(int from, int to, float t) {
		float clamped = Math.max(0.0F, Math.min(1.0F, t));
		int a = (int) (((from >>> 24) & 0xFF) + (((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * clamped);
		int r = (int) (((from >>> 16) & 0xFF) + (((to >>> 16) & 0xFF) - ((from >>> 16) & 0xFF)) * clamped);
		int g = (int) (((from >>> 8) & 0xFF) + (((to >>> 8) & 0xFF) - ((from >>> 8) & 0xFF)) * clamped);
		int b = (int) ((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * clamped);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	/**
	 * Frame-rate independent easing towards a target.
	 *
	 * <p>{@code rate} is roughly "how many times per second the remaining gap is
	 * closed"; 14 is a crisp 150 ms settle, 8 a soft 300 ms one. Clamping the
	 * delta keeps a stalled frame from teleporting the value.</p>
	 */
	public static float approach(float current, float target, float rate, float deltaSeconds) {
		float step = 1.0F - (float) Math.exp(-rate * Math.max(0.0F, Math.min(deltaSeconds, 0.1F)));
		return current + (target - current) * step;
	}

	/** Top edge that centres one line of {@code font} in a box of {@code height}. */
	public static int textY(Font font, int y, int height) {
		return y + Math.max(0, (height - font.lineHeight) / 2);
	}

	/** Horizontal distance a corner row is pushed in from the edge. */
	private static int cornerInset(int radius, int row) {
		double dy = radius - row - 0.5D;
		double span = Math.max(0.0D, (double) radius * radius - dy * dy);
		return radius - (int) Math.round(Math.sqrt(span));
	}

	public static void roundedRect(GuiGraphics graphics, int x, int y, int width, int height, int radius, int color) {
		if (width <= 0 || height <= 0) {
			return;
		}

		int r = Math.min(Math.min(radius, MAX_RADIUS), Math.min(width / 2, height / 2));

		if (r <= 0) {
			graphics.fill(x, y, x + width, y + height, color);
			return;
		}

		if (r < AA_MIN_RADIUS) {
			bandRect(graphics, x, y, width, height, r, color);
		} else {
			smoothRect(graphics, x, y, width, height, r, color);
		}
	}

	/**
	 * Integer-inset path.
	 *
	 * <p>Each run of rows with the same inset is one quad, mirrored to the
	 * bottom edge, and the middle is a single quad. The bands must not overlap:
	 * a translucent surface painted twice is twice as bright, which is why the
	 * older "full remaining height" trick only ever worked for opaque fills.</p>
	 */
	private static void bandRect(GuiGraphics graphics, int x, int y, int width, int height, int r, int color) {
		int[] insets = INSETS[r];
		int row = 0;

		while (row < r) {
			int inset = insets[row];
			int end = row + 1;

			while (end < r && insets[end] == inset) {
				end++;
			}

			graphics.fill(x + inset, y + row, x + width - inset, y + end, color);
			graphics.fill(x + inset, y + height - end, x + width - inset, y + height - row, color);
			row = end;
		}

		graphics.fill(x, y + r, x + width, y + height - r, color);
	}

	/**
	 * Half-pixel path: sample the arc every half GUI pixel and blend the edge
	 * cell with its coverage. At GUI scale 2 and above one half GUI pixel is one
	 * physical pixel, so the corner lands exactly where it should and the
	 * remaining seam is a single blended column.
	 */
	private static void smoothRect(GuiGraphics graphics, int x, int y, int width, int height, int r, int color) {
		int baseAlpha = color >>> 24;

		if (baseAlpha == 0) {
			return;
		}

		graphics.pose().pushMatrix();
		graphics.pose().scale(0.5F, 0.5F);

		int x0 = x * 2;
		int y0 = y * 2;
		int x1 = (x + width) * 2;
		int y1 = (y + height) * 2;
		int rr = r * 2;
		int rgb = color & 0x00FFFFFF;

		graphics.fill(x0, y0 + rr, x1, y1 - rr, color);

		int row = 0;

		while (row < rr) {
			int solid = arcInset(rr, row);
			int end = row + 1;
			double coverage = solid - arcInsetExact(rr, row);

			while (end < rr && arcInset(rr, end) == solid) {
				coverage += solid - arcInsetExact(rr, end);
				end++;
			}

			int left = x0 + solid;
			int right = x1 - solid;
			int edge = (int) Math.round(baseAlpha * coverage / (end - row));

			if (right > left) {
				graphics.fill(left, y0 + row, right, y0 + end, color);
				graphics.fill(left, y1 - end, right, y1 - row, color);
			}

			if (edge > 0) {
				int fringe = (edge << 24) | rgb;
				graphics.fill(left - 1, y0 + row, left, y0 + end, fringe);
				graphics.fill(right, y0 + row, right + 1, y0 + end, fringe);
				graphics.fill(left - 1, y1 - end, left, y1 - row, fringe);
				graphics.fill(right, y1 - end, right + 1, y1 - row, fringe);
			}

			row = end;
		}

		graphics.pose().popMatrix();
	}

	/** Inset of arc row {@code row}, in half GUI pixels, rounded outwards. */
	private static int arcInset(int rr, int row) {
		return (int) Math.ceil(arcInsetExact(rr, row));
	}

	private static double arcInsetExact(int rr, int row) {
		double dy = rr - row - 0.5D;
		double span = Math.max(0.0D, (double) rr * rr - dy * dy);
		return rr - Math.sqrt(span);
	}

	/** Filled surface with a 1 px border, the base shape of every control. */
	public static void outlined(GuiGraphics graphics, int x, int y, int width, int height, int radius,
			int fill, int border) {
		roundedRect(graphics, x, y, width, height, radius, border);
		roundedRect(graphics, x + 1, y + 1, width - 2, height - 2, Math.max(0, radius - 1), fill);
	}

	public static void circle(GuiGraphics graphics, int centerX, int centerY, int radius, int color) {
		if (radius <= 0) {
			return;
		}

		if (radius >= CIRCLE_AA_MIN_RADIUS) {
			smoothCircle(graphics, centerX, centerY, radius, color);
			return;
		}

		for (int dy = -radius; dy <= radius; dy++) {
			int half = (int) Math.sqrt((double) radius * radius - (double) dy * dy);
			graphics.fill(centerX - half, centerY + dy, centerX + half + 1, centerY + dy + 1, color);
		}
	}

	private static void smoothCircle(GuiGraphics graphics, int centerX, int centerY, int radius, int color) {
		int baseAlpha = color >>> 24;

		if (baseAlpha == 0) {
			return;
		}

		graphics.pose().pushMatrix();
		graphics.pose().scale(0.5F, 0.5F);

		int cx = centerX * 2 + 1;
		int cy = centerY * 2 + 1;
		int rr = radius * 2;
		int rgb = color & 0x00FFFFFF;

		int rows = rr * 2;
		int row = 0;

		while (row < rows) {
			int half = circleHalf(rr, row);
			int end = row + 1;
			double coverage = circleHalfExact(rr, row) - half;

			while (end < rows && circleHalf(rr, end) == half) {
				coverage += circleHalfExact(rr, end) - half;
				end++;
			}

			int left = cx - half;
			int right = cx + half;
			int top = cy - rr + row;
			int bottom = cy - rr + end;

			if (right > left) {
				graphics.fill(left, top, right, bottom, color);
			}

			int edge = (int) Math.round(baseAlpha * coverage / (end - row));

			if (edge > 0) {
				int fringe = (edge << 24) | rgb;
				graphics.fill(left - 1, top, left, bottom, fringe);
				graphics.fill(right, top, right + 1, bottom, fringe);
			}

			row = end;
		}

		graphics.pose().popMatrix();
	}

	private static int circleHalf(int rr, int row) {
		return (int) Math.floor(circleHalfExact(rr, row));
	}

	private static double circleHalfExact(int rr, int row) {
		double dy = row - rr + 0.5D;
		double span = Math.max(0.0D, (double) rr * rr - dy * dy);
		return Math.sqrt(span);
	}

	public static void ring(GuiGraphics graphics, int centerX, int centerY, int radius, int thickness, int color) {
		int inner = Math.max(0, radius - thickness);

		for (int dy = -radius; dy <= radius; dy++) {
			int outerHalf = (int) Math.sqrt((double) radius * radius - (double) dy * dy);

			if (Math.abs(dy) >= inner) {
				graphics.fill(centerX - outerHalf, centerY + dy, centerX + outerHalf + 1, centerY + dy + 1, color);
			} else {
				int innerHalf = (int) Math.sqrt((double) inner * inner - (double) dy * dy);
				graphics.fill(centerX - outerHalf, centerY + dy, centerX - innerHalf, centerY + dy + 1, color);
				graphics.fill(centerX + innerHalf + 1, centerY + dy, centerX + outerHalf + 1, centerY + dy + 1, color);
			}
		}
	}

	/** One pixel hairline; the only separator the menu uses. */
	public static void hairline(GuiGraphics graphics, int x, int y, int width, int color) {
		if (width > 0) {
			graphics.fill(x, y, x + width, y + 1, color);
		}
	}

	/** Smoothstep, for expansion and entrance curves that start and end at rest. */
	public static float smoothstep(float value) {
		float t = clamp01(value);
		return t * t * (3.0F - 2.0F * t);
	}

	public static float clamp01(float value) {
		return Math.max(0.0F, Math.min(1.0F, value));
	}

	/**
	 * Clears the nested scissor stack. Call once at the start of every frame so
	 * a screen that closed mid-render cannot leave a clip behind. Only clips
	 * that this class enabled are popped: {@link GuiGraphics#disableScissor()}
	 * throws when the stack is already empty, and vanilla may own a clip.
	 */
	public static void resetScissor(GuiGraphics graphics) {
		while (scissorDepth > 0) {
			scissorDepth--;
			graphics.disableScissor();
		}
	}

	/**
	 * Pushes a clip intersected with the current one. The rectangle is in GUI
	 * coordinates, matching {@link GuiGraphics#enableScissor}. Returns false when
	 * the depth cap is reached; the caller must then skip its matching
	 * {@link #popScissor} so the two stacks stay balanced.
	 */
	public static boolean pushScissor(GuiGraphics graphics, int x1, int y1, int x2, int y2) {
		if (x2 < x1) {
			x2 = x1;
		}

		if (y2 < y1) {
			y2 = y1;
		}

		if (scissorDepth > 0) {
			int parent = (scissorDepth - 1) * 4;
			x1 = Math.max(x1, SCISSORS[parent]);
			y1 = Math.max(y1, SCISSORS[parent + 1]);
			x2 = Math.min(x2, SCISSORS[parent + 2]);
			y2 = Math.min(y2, SCISSORS[parent + 3]);
		}

		if (x2 < x1 || y2 < y1) {
			x2 = x1;
			y2 = y1;
		}

		if (scissorDepth >= SCISSOR_LEVELS) {
			// Fail soft: keep the current clip rather than corrupting the stack.
			return false;
		}

		int slot = scissorDepth * 4;
		SCISSORS[slot] = x1;
		SCISSORS[slot + 1] = y1;
		SCISSORS[slot + 2] = x2;
		SCISSORS[slot + 3] = y2;
		scissorDepth++;
		graphics.enableScissor(x1, y1, x2, y2);
		return true;
	}

	/**
	 * Pops one clip. {@link GuiGraphics#disableScissor()} restores the parent
	 * clip from its own stack, so this class never re-enables a rectangle here.
	 */
	public static void popScissor(GuiGraphics graphics) {
		if (scissorDepth == 0) {
			return;
		}

		scissorDepth--;
		graphics.disableScissor();
	}

	/**
	 * A filled chevron drawn as a triangle, rotated around its centre. Zero
	 * degrees points right, 90 degrees points down; the card animates between
	 * the two instead of swapping glyphs.
	 */
	public static void chevron(GuiGraphics graphics, int centerX, int centerY, int size, float degrees, int color) {
		if (size <= 0) {
			return;
		}

		graphics.pose().pushMatrix();
		graphics.pose().translate(centerX, centerY);
		graphics.pose().rotate((float) Math.toRadians(degrees));
		int left = -size / 2;

		for (int row = -size; row <= size; row++) {
			float taper = 1.0F - Math.abs(row) / (float) size;
			int width = Math.max(1, Math.round(size * taper));
			graphics.fill(left, row, left + width, row + 1, color);
		}

		graphics.pose().popMatrix();
	}

	/**
	 * Soft shadow behind the window and the popover: a few expanding rounded
	 * bands, each lighter than the last. The surfaces draw over the middle, so
	 * only the fringe is visible.
	 */
	public static void shadow(GuiGraphics graphics, int x, int y, int width, int height, int radius, int spread) {
		for (int step = spread; step >= 1; step--) {
			int alpha = Math.max(2, 20 - step * 3);
			roundedRect(graphics, x - step, y - step + 2, width + step * 2, height + step * 2,
				radius + step, (alpha << 24));
		}
	}

	/**
	 * Greedy word wrap for card descriptions. Called only when the card's
	 * content width changes; the result is cached by the card.
	 */
	public static String[] wrap(Font font, String text, int maxWidth) {
		if (text == null || text.isEmpty() || maxWidth <= 0) {
			return new String[0];
		}

		List<String> lines = new ArrayList<>(3);
		int start = 0;

		while (start < text.length()) {
			while (start < text.length() && text.charAt(start) == ' ') {
				start++;
			}

			if (start >= text.length()) {
				break;
			}

			int end = start;
			int lastSpace = -1;

			while (end < text.length()) {
				char character = text.charAt(end);

				if (character == ' ') {
					lastSpace = end;
				}

				if (font.width(text.substring(start, end + 1)) > maxWidth) {
					break;
				}

				end++;
			}

			if (end >= text.length()) {
				lines.add(text.substring(start));
				break;
			}

			int cut = lastSpace > start ? lastSpace : Math.max(start + 1, end);
			lines.add(text.substring(start, cut));
			start = cut;
		}

		return lines.toArray(new String[0]);
	}

	/**
	 * Draws a bar rotated around its centre. The matrix stack is the only way to
	 * get a diagonal line out of axis-aligned fills, and it is cheap.
	 */
	public static void rotatedBar(GuiGraphics graphics, float centerX, float centerY, float length, float thickness,
			float degrees, int color) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(centerX, centerY);
		graphics.pose().rotate((float) Math.toRadians(degrees));
		graphics.fill((int) -length / 2, (int) -thickness / 2, (int) Math.ceil(length / 2.0F),
			(int) Math.ceil(thickness / 2.0F), color);
		graphics.pose().popMatrix();
	}

	/**
	 * Splits a label into single-glyph strings once, so tracked text can be drawn
	 * every frame without allocating a string per character.
	 */
	public static String[] glyphs(String text) {
		String[] out = new String[text.length()];

		for (int index = 0; index < out.length; index++) {
			out[index] = String.valueOf(text.charAt(index));
		}

		return out;
	}

	/** Uppercase text with manual tracking, for headings and tab labels. */
	public static void spacedString(GuiGraphics graphics, Font font, String[] glyphs, int x, int y, int color,
			int spacing, boolean shadow) {
		int cursor = x;

		for (String glyph : glyphs) {
			graphics.drawString(font, glyph, cursor, y, color, shadow);
			cursor += font.width(glyph) + spacing;
		}
	}

	/** Width of tracked text, for laying out a rule after a heading. */
	public static int spacedWidth(Font font, String[] glyphs, int spacing) {
		int width = -spacing;

		for (String glyph : glyphs) {
			width += font.width(glyph) + spacing;
		}

		return Math.max(0, width);
	}

	/** Draws the string trimmed to {@code maxWidth}, with an ellipsis when cut. */
	public static String trim(Font font, String text, int maxWidth) {
		if (font.width(text) <= maxWidth) {
			return text;
		}

		return font.plainSubstrByWidth(text, Math.max(0, maxWidth - font.width("..."))) + "...";
	}
}
