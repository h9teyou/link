package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Flat action button: filled for the primary action, a whisper of white for the rest. */
public final class MenuButton extends MenuWidget {
	private final String label;
	private final boolean primary;
	private final Runnable action;

	public MenuButton(String labelKey, boolean primary, Runnable action) {
		this.label = Component.translatable(labelKey).getString();
		this.primary = primary;
		this.action = action;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds) {
		Font font = MenuFont.regular();
		boolean hovered = isOver(mouseX, mouseY);
		hover = Draw.approach(hover, hovered ? 1.0F : 0.0F, 20.0F, deltaSeconds);

		if (primary) {
			Draw.roundedRect(graphics, x, y, width, height, MenuTheme.RADIUS_ROW,
				Draw.mix(MenuTheme.ACCENT, MenuTheme.ACCENT_HOVER, hover));
		} else {
			// A quiet surface rather than an outline: the secondary action is a
			// control, but it must not compete with the solid primary beside it.
			Draw.roundedRect(graphics, x, y, width, height, MenuTheme.RADIUS_ROW,
				Draw.mix(MenuTheme.GHOST, MenuTheme.GHOST_HOVER, hover));
		}

		int color = primary
			? MenuTheme.TEXT_ON_ACCENT
			: Draw.mix(MenuTheme.TEXT_SOFT, MenuTheme.TEXT, hover);
		String shown = Draw.trim(font, label, width - 12);
		graphics.drawString(font, shown, x + (width - font.width(shown)) / 2, Draw.textY(font, y, height), color,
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
