package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Procedural tab icons.
 *
 * <p>Drawn from primitives rather than emoji or a texture sheet: the vanilla
 * font has no colour emoji, and a texture would need a second asset for every
 * tint. Each icon lives in a 16x16 box and is scaled by the caller.</p>
 */
public enum MenuIcon {
	CROSSHAIR,
	LAYERS,
	CAMERA,
	SPARKLE;

	public void render(GuiGraphics graphics, int x, int y, int size, int color) {
		float scale = size / 16.0F;
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale, scale);

		switch (this) {
			case CROSSHAIR -> {
				graphics.fill(7, 1, 9, 6, color);
				graphics.fill(7, 10, 9, 15, color);
				graphics.fill(1, 7, 6, 9, color);
				graphics.fill(10, 7, 15, 9, color);
				graphics.fill(7, 7, 9, 9, color);
			}
			case LAYERS -> {
				Draw.roundedRect(graphics, 2, 3, 12, 3, 1, color);
				Draw.roundedRect(graphics, 3, 7, 10, 3, 1, Draw.alpha(color, 190));
				Draw.roundedRect(graphics, 4, 11, 8, 3, 1, Draw.alpha(color, 130));
			}
			case CAMERA -> {
				Draw.roundedRect(graphics, 1, 4, 14, 9, 2, color);
				Draw.roundedRect(graphics, 5, 2, 5, 2, 1, color);
				Draw.ring(graphics, 8, 8, 4, 2, MenuTheme.PANEL_TOP);
				Draw.circle(graphics, 8, 8, 1, MenuTheme.PANEL_TOP);
			}
			case SPARKLE -> {
				for (int row = -6; row <= 6; row++) {
					int half = 6 - Math.abs(row);
					graphics.fill(8 - half, 8 + row, 8 + half + 1, 8 + row + 1, color);
				}
				Draw.circle(graphics, 13, 3, 1, Draw.alpha(color, 180));
			}
		}

		graphics.pose().popMatrix();
	}
}
