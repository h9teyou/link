package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Compact two-column toggle: the whole chip is the control, filled when on.
 *
 * <p>Nine HUD elements as full rows would push the tab into a scroll; chips give
 * the player the whole list at a glance while staying readable.</p>
 */
public final class ChipToggle extends MenuWidget {
	private final String label;
	private final BooleanSupplier getter;
	private final Consumer<Boolean> setter;

	public ChipToggle(String labelKey, BooleanSupplier getter, Consumer<Boolean> setter) {
		this.label = Component.translatable(labelKey).getString();
		this.getter = getter;
		this.setter = setter;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds) {
		Font font = MenuFont.regular();
		boolean hovered = interactive() && isOver(mouseX, mouseY);
		boolean on = getter.getAsBoolean();

		int fill;
		int border;
		int textColor;

		if (hovered) {
			fill = MenuTheme.SURFACE_HOVER;
			border = MenuTheme.SURFACE_HOVER;
			textColor = MenuTheme.TEXT_ON_DARK;
		} else if (on) {
			fill = MenuTheme.ENABLED;
			border = 0xFFD5CFC5;
			textColor = MenuTheme.TEXT;
		} else {
			fill = MenuTheme.SURFACE;
			border = MenuTheme.PANEL_BORDER;
			textColor = MenuTheme.TEXT_SOFT;
		}

		if (!interactive()) {
			fill = Draw.alpha(fill, 150);
			textColor = MenuTheme.DIM;
		}

		Draw.outlined(graphics, x, y, width, height, height / 2, fill, border);

		String shown = Draw.trim(font, label, width - 16);
		graphics.drawString(font, shown, x + 8, Draw.textY(font, y, height), textColor, false);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (!interactive() || button != 0 || !isOver(mouseX, mouseY)) {
			return false;
		}

		setter.accept(!getter.getAsBoolean());
		UiSound.toggle();
		return true;
	}
}
