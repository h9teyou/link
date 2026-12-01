package dev.aurora.client.hud;

import dev.aurora.client.config.AuroraConfig;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * A HUD block Aurora can lay out and move.
 *
 * <p>Measurement is separate from drawing so the editor can hit-test a module
 * without painting it, and so the anchor can be resolved before the first pixel
 * is written. Implementations must not allocate in either method: both run
 * every frame while the editor is open.</p>
 */
public interface HudModule {
	boolean isEnabled();

	AuroraConfig.HudPlacement placement();

	int hudWidth(Font font);

	int hudHeight(Font font);

	void renderAt(GuiGraphics graphics, Font font, int x, int y);
}
