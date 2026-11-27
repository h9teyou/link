package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Pill action button: charcoal for the primary action, soft grey for the rest. */
public final class MenuButton extends MenuWidget {
	private final String label;
	private final boolean primary;
	private final Runnable action;
	private float hover;

	public MenuButton(String labelKey, boolean primary, Runnable action) {
		this.label = Component.translatable(labelKey).getString();
		this.primary = primary;
		this.action = action;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds) {
		Font font = MenuFont.regular();
		boolean hovered = isOver(mouseX, mouseY);
		hover += ((hovered ? 1.0F : 0.0F) - hover) * Math.min(1.0F, deltaSeconds * 20.0F);

		if (primary) {
			Draw.roundedRect(graphics, x, y, width, height, height / 2,
				Draw.mix(MenuTheme.ACCENT, MenuTheme.ACCENT_LIGHT, hover));
		} else {
			Draw.outlined(graphics, x, y, width, height, height / 2,
				Draw.mix(MenuTheme.SURFACE, MenuTheme.ENABLED, hover), MenuTheme.PANEL_BORDER);
		}

		int color = primary ? MenuTheme.TEXT_ON_DARK : Draw.mix(MenuTheme.TEXT_SOFT, MenuTheme.TEXT, hover);
		graphics.drawString(font, label, x + (width - font.width(label)) / 2, Draw.textY(font, y, height), color,
			false);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button != 0 || !isOver(mouseX, mouseY)) {
			return false;
		}

		action.run();
		UiSound.click();
		return true;
	}
}
