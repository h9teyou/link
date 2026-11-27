package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Compact uppercase subheading inside a tab.
 *
 * <p>Used to separate groups (world, screen, removals) without spending a whole
 * row on a heading. It sits on the window surface, so light tracked text without
 * a shadow is enough.</p>
 */
public final class SubheaderRow extends MenuWidget {
	private final String[] glyphs;

	public SubheaderRow(String labelKey) {
		this.glyphs = Draw.glyphs(Component.translatable(labelKey).getString().toUpperCase(Locale.ROOT));
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds) {
		Draw.spacedString(graphics, MenuFont.bold(), glyphs, x + 2, y + 4,
			MenuTheme.TEXT_ON_DARK, 1, false);
	}
}
