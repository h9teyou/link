package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Aurora mark: an "A" monogram over a three-beam aurora underline.
 *
 * <p>Chosen from three concepts built with the logo-design skill: a monogram
 * beats an abstract arc and a pictorial prism because the "A" survives the
 * 16 px test, while the three bars carry the aurora idea without drawing a
 * literal sky. The mark is drawn from primitives instead of a texture so it
 * stays crisp at every GUI scale and needs no asset pipeline.</p>
 *
 * <p>The strict menu has no badge behind it: on the near-black header the white
 * monogram and the three accent beams are enough.</p>
 */
public final class Logo {
	private static final int CYAN = 0xFF6FD3FF;
	private static final int VIOLET = 0xFF8B7BFF;

	private Logo() {
	}

	public static void render(GuiGraphics graphics, int x, int y, int size) {
		float scale = size / 24.0F;
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale, scale);

		// Monogram "A": two beams and a crossbar.
		Draw.rotatedBar(graphics, 7.6F, 9.4F, 14.6F, 2.6F, -67.8F, MenuTheme.TEXT);
		Draw.rotatedBar(graphics, 16.4F, 9.4F, 14.6F, 2.6F, 67.8F, MenuTheme.TEXT);
		graphics.fill(6, 12, 18, 14, MenuTheme.TEXT);

		// Aurora underline: one beam per colour of the accent ramp.
		graphics.fill(5, 19, 10, 21, CYAN);
		graphics.fill(11, 19, 16, 21, MenuTheme.ACCENT);
		graphics.fill(17, 19, 22, 21, VIOLET);

		graphics.pose().popMatrix();
	}
}
