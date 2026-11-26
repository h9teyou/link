package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.function.IntConsumer;

/**
 * Compact HSV colour picker drawn as an overlay.
 *
 * <p>The saturation/value square is approximated with vertical and horizontal
 * bands instead of a per-pixel texture: 48 fills per frame, no texture upload,
 * and the banding is invisible at GUI scale. Hue is a separate strip, which is
 * the interaction model players already know from image editors.</p>
 */
public final class ColorPickerPopup {
	private static final int WIDTH = 188;
	private static final int HEIGHT = 158;
	private static final int PAD = 12;
	private static final int SV_WIDTH = WIDTH - PAD * 2;
	private static final int SV_HEIGHT = 84;
	private static final int HUE_TOP = PAD + SV_HEIGHT + 10;
	private static final int HUE_HEIGHT = 10;

	private final IntConsumer onChange;
	private final Runnable onClose;

	private int x;
	private int y;
	private float hue;
	private float saturation;
	private float value;
	private int color;
	private String hex = "";
	private boolean draggingSquare;
	private boolean draggingHue;

	public ColorPickerPopup(IntConsumer onChange, Runnable onClose) {
		this.onChange = onChange;
		this.onClose = onClose;
	}

	public void open(int argb, int anchorX, int anchorY, int screenWidth, int screenHeight) {
		float[] hsv = rgbToHsv(argb);
		hue = hsv[0];
		saturation = hsv[1];
		value = hsv[2];
		// Seed the preview without notifying: opening the picker must not mark
		// the config dirty or push a no-op write.
		recompute();

		x = anchorX - WIDTH + 40;
		y = anchorY + 6;

		if (x < 8) {
			x = 8;
		}

		if (x + WIDTH > screenWidth - 8) {
			x = screenWidth - WIDTH - 8;
		}

		if (y + HEIGHT > screenHeight - 8) {
			y = anchorY - HEIGHT - 6;
		}

		if (y < 8) {
			y = 8;
		}
	}

	public void close() {
		draggingSquare = false;
		draggingHue = false;
	}

	public boolean contains(double mouseX, double mouseY) {
		return mouseX >= x && mouseX < x + WIDTH && mouseY >= y && mouseY < y + HEIGHT;
	}

	public void render(GuiGraphics graphics, int mouseX, int mouseY) {
		Font font = MenuFont.regular();

		Draw.outlined(graphics, x, y, WIDTH, HEIGHT, MenuTheme.RADIUS_PANEL, MenuTheme.PANEL_TOP,
			MenuTheme.PANEL_BORDER);

		int squareX = x + PAD;
		int squareY = y + PAD;

		// Saturation: white on the left, pure hue on the right.
		for (int band = 0; band < 24; band++) {
			float s = band / 23.0F;
			int bandX = squareX + (int) (SV_WIDTH * band / 24.0F);
			int bandRight = squareX + (int) (SV_WIDTH * (band + 1) / 24.0F) + 1;
			graphics.fill(bandX, squareY, bandRight, squareY + SV_HEIGHT, hsvToRgb(hue, s, 1.0F));
		}

		// Value: transparent at the top, black at the bottom.
		for (int band = 0; band < 24; band++) {
			int alpha = (int) (255 * band / 23.0F);
			int bandY = squareY + (int) (SV_HEIGHT * band / 24.0F);
			int bandBottom = squareY + (int) (SV_HEIGHT * (band + 1) / 24.0F) + 1;
			graphics.fill(squareX, bandY, squareX + SV_WIDTH, bandBottom, Draw.argb(alpha, 0, 0, 0));
		}

		int markerX = squareX + (int) (saturation * (SV_WIDTH - 1));
		int markerY = squareY + (int) ((1.0F - value) * (SV_HEIGHT - 1));
		Draw.ring(graphics, markerX, markerY, 5, 1, 0xB0000000);
		Draw.ring(graphics, markerX, markerY, 4, 1, 0xFFFFFFFF);

		int hueX = x + PAD;
		int hueY = y + HUE_TOP;

		for (int band = 0; band < 24; band++) {
			int bandX = hueX + (int) (SV_WIDTH * band / 24.0F);
			int bandRight = hueX + (int) (SV_WIDTH * (band + 1) / 24.0F) + 1;
			graphics.fill(bandX, hueY, bandRight, hueY + HUE_HEIGHT, hsvToRgb(band / 24.0F, 1.0F, 1.0F));
		}

		int hueMarker = hueX + (int) (hue * (SV_WIDTH - 1));
		graphics.fill(hueMarker - 1, hueY - 3, hueMarker + 2, hueY + HUE_HEIGHT + 3, 0xFFFFFFFF);
		graphics.fill(hueMarker, hueY - 2, hueMarker + 1, hueY + HUE_HEIGHT + 2, MenuTheme.PANEL_TOP);

		int previewY = y + HEIGHT - 24;
		Draw.outlined(graphics, x + PAD, previewY, 20, 14, 2, 0xFF000000 | (color & 0xFFFFFF),
			MenuTheme.PANEL_BORDER);
		graphics.drawString(font, hex, x + PAD + 28, previewY + 1, MenuTheme.TEXT_SOFT, false);
		graphics.drawString(font, "esc", x + WIDTH - PAD - font.width("esc"), previewY + 1, MenuTheme.DIM, false);
	}

	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button != 0) {
			return false;
		}

		if (!contains(mouseX, mouseY)) {
			close();
			onClose.run();
			return true;
		}

		if (insideSquare(mouseX, mouseY)) {
			draggingSquare = true;
			updateSquare(mouseX, mouseY);
			return true;
		}

		if (insideHue(mouseX, mouseY)) {
			draggingHue = true;
			updateHue(mouseX);
			return true;
		}

		return true;
	}

	public void mouseDragged(double mouseX, double mouseY) {
		if (draggingSquare) {
			updateSquare(mouseX, mouseY);
		} else if (draggingHue) {
			updateHue(mouseX);
		}
	}

	public void mouseReleased(double mouseX, double mouseY) {
		draggingSquare = false;
		draggingHue = false;
	}

	private boolean insideSquare(double mouseX, double mouseY) {
		return mouseX >= x + PAD && mouseX < x + PAD + SV_WIDTH
			&& mouseY >= y + PAD && mouseY < y + PAD + SV_HEIGHT;
	}

	private boolean insideHue(double mouseX, double mouseY) {
		return mouseX >= x + PAD && mouseX < x + PAD + SV_WIDTH
			&& mouseY >= y + HUE_TOP && mouseY < y + HUE_TOP + HUE_HEIGHT;
	}

	private void updateSquare(double mouseX, double mouseY) {
		saturation = clamp((float) ((mouseX - (x + PAD)) / SV_WIDTH));
		value = 1.0F - clamp((float) ((mouseY - (y + PAD)) / SV_HEIGHT));
		recompute();
		onChange.accept(color);
	}

	private void updateHue(double mouseX) {
		hue = clamp((float) ((mouseX - (x + PAD)) / SV_WIDTH));
		recompute();
		onChange.accept(color);
	}

	private void recompute() {
		color = hsvToRgb(hue, saturation, value);
		hex = String.format("#%06X", color & 0xFFFFFF);
	}

	private static float clamp(float value) {
		return Math.max(0.0F, Math.min(1.0F, value));
	}

	private static int hsvToRgb(float hue, float saturation, float value) {
		int sector = (int) (hue * 6.0F) % 6;
		float fraction = hue * 6.0F - (float) Math.floor(hue * 6.0F);
		float p = value * (1.0F - saturation);
		float q = value * (1.0F - fraction * saturation);
		float t = value * (1.0F - (1.0F - fraction) * saturation);

		float red;
		float green;
		float blue;

		switch (sector) {
			case 0 -> {
				red = value;
				green = t;
				blue = p;
			}
			case 1 -> {
				red = q;
				green = value;
				blue = p;
			}
			case 2 -> {
				red = p;
				green = value;
				blue = t;
			}
			case 3 -> {
				red = p;
				green = q;
				blue = value;
			}
			case 4 -> {
				red = t;
				green = p;
				blue = value;
			}
			default -> {
				red = value;
				green = p;
				blue = q;
			}
		}

		return 0xFF000000
			| ((int) (red * 255.0F + 0.5F) << 16)
			| ((int) (green * 255.0F + 0.5F) << 8)
			| (int) (blue * 255.0F + 0.5F);
	}

	private static float[] rgbToHsv(int argb) {
		float red = ((argb >> 16) & 0xFF) / 255.0F;
		float green = ((argb >> 8) & 0xFF) / 255.0F;
		float blue = (argb & 0xFF) / 255.0F;
		float maximum = Math.max(red, Math.max(green, blue));
		float minimum = Math.min(red, Math.min(green, blue));
		float delta = maximum - minimum;
		float hue = 0.0F;

		if (delta > 0.0001F) {
			if (maximum == red) {
				hue = ((green - blue) / delta) / 6.0F;
			} else if (maximum == green) {
				hue = (2.0F + (blue - red) / delta) / 6.0F;
			} else {
				hue = (4.0F + (red - green) / delta) / 6.0F;
			}
		}

		if (hue < 0.0F) {
			hue += 1.0F;
		}

		float saturation = maximum <= 0.0001F ? 0.0F : delta / maximum;
		return new float[] {hue, saturation, maximum};
	}
}
