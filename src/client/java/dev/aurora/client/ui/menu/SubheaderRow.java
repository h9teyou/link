package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Compact uppercase subheading inside a tab.
 *
 * <p>Used to separate groups (world, screen, removals) without spending a whole
 * row on a heading. A hairline runs from the label to the end of the column,
 * which groups the rows under it without adding another box.</p>
 */
public final class SubheaderRow extends MenuWidget {
	private final String[] glyphs;

	public SubheaderRow(String labelKey) {
		this.glyphs = Draw.glyphs(Component.translatable(labelKey).getString().toUpperCase(Locale.ROOT));
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds) {
		int textY = y + 5;
		Draw.spacedString(graphics, MenuFont.bold(), glyphs, x + 10, textY, MenuTheme.MUTED, 1, false);

		int textEnd = x + 10 + Draw.spacedWidth(MenuFont.bold(), glyphs, 1);
		Draw.hairline(graphics, textEnd + 8, textY + MenuFont.bold().lineHeight / 2, x + width - 10 - textEnd - 8,
			MenuTheme.RAIL_LINE);
	}
}
