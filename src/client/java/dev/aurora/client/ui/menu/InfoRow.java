package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Read-only label/value pair, drawn on the same pill as an interactive row. */
public final class InfoRow extends MenuWidget {
	private final String label;
	private final String value;

	public InfoRow(String labelKey, String value) {
		this.label = Component.translatable(labelKey).getString();
		this.value = value;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds) {
		Font font = MenuFont.regular();
		Draw.roundedRect(graphics, x, y, width, height, MenuTheme.RADIUS_CARD, MenuTheme.SURFACE);

		int textY = Draw.textY(font, y, height);
		int labelWidth = Math.max(0, width - font.width(value) - 24);
		String shownLabel = Draw.trim(font, label, labelWidth);
		graphics.drawString(font, shownLabel, x + 10, textY, MenuTheme.MUTED, false);
		graphics.drawString(font, value, x + width - 10 - font.width(value), textY, MenuTheme.TEXT, false);
	}
}
