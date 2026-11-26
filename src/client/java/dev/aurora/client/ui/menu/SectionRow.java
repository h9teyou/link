package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Small uppercase section heading with a hairline divider. */
public final class SectionRow extends MenuWidget {
	private final String[] glyphs;

	public SectionRow(String labelKey) {
		this.glyphs = Draw.glyphs(Component.translatable(labelKey).getString().toUpperCase(Locale.ROOT));
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds) {
		Font font = MenuFont.bold();
		int textWidth = Draw.spacedWidth(font, glyphs, 1);
		int baseline = y + height / 2 + 2;
		Draw.spacedString(graphics, font, glyphs, x + 10, baseline - 8, MenuTheme.MUTED, 1, false);

		int lineStart = x + 10 + textWidth + 10;

		if (lineStart < x + width - 10) {
			graphics.fill(lineStart, baseline - 4, x + width - 10, baseline - 3, MenuTheme.HAIRLINE);
		}
	}
}
