package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Flat action button: solid blue for the primary action, outlined for the rest. */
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
			Draw.roundedRect(graphics, x, y, width, height, MenuTheme.RADIUS_CONTROL,
				Draw.mix(MenuTheme.ACCENT, MenuTheme.ACCENT_LIGHT, hover));
		} else {
			Draw.outlined(graphics, x, y, width, height, MenuTheme.RADIUS_CONTROL,
				Draw.mix(MenuTheme.PANEL_TOP, MenuTheme.SURFACE_HOVER, hover), MenuTheme.PANEL_BORDER);
		}

		int color = primary ? 0xFFFFFFFF : Draw.mix(MenuTheme.TEXT_SOFT, MenuTheme.TEXT, hover);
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
