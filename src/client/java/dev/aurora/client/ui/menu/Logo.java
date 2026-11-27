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
 * <p>The mark is drawn from primitives instead of a texture so it stays crisp
 * at every GUI scale and needs no asset pipeline. It is a light mark with a
 * dark drop shadow, which reads well on the graphite window header.</p>
 */
public final class Logo {
	private static final int BEAM_LIGHT = 0xFFF8F6F2;
	private static final int BEAM_MID = 0xFFD8D3CA;
	private static final int BEAM_DARK = 0xFFA9A399;
	private static final int SHADOW = 0x99000000;

	private Logo() {
	}

	public static void render(GuiGraphics graphics, int x, int y, int size) {
		draw(graphics, x + 1, y + 1, size, SHADOW, SHADOW, SHADOW, SHADOW);
		draw(graphics, x, y, size, BEAM_LIGHT, BEAM_LIGHT, BEAM_MID, BEAM_DARK);
	}

	private static void draw(GuiGraphics graphics, int x, int y, int size, int monogram, int beamLight,
			int beamMid, int beamDark) {
		float scale = size / 24.0F;
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale, scale);

		// Monogram "A": two beams and a crossbar.
		Draw.rotatedBar(graphics, 7.6F, 9.4F, 14.6F, 2.6F, -67.8F, monogram);
		Draw.rotatedBar(graphics, 16.4F, 9.4F, 14.6F, 2.6F, 67.8F, monogram);
		graphics.fill(6, 12, 18, 14, monogram);

		// Aurora underline: one beam per step of the grey ramp.
		graphics.fill(5, 19, 10, 21, beamLight);
		graphics.fill(11, 19, 16, 21, beamMid);
		graphics.fill(17, 19, 22, 21, beamDark);

		graphics.pose().popMatrix();
	}
}
