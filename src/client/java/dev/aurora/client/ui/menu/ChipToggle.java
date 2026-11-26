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

		int fill = on ? MenuTheme.ACCENT_DIM : MenuTheme.SURFACE;

		if (hovered) {
			fill = on ? Draw.mix(MenuTheme.ACCENT_DIM, MenuTheme.ACCENT, 0.25F) : MenuTheme.SURFACE_HOVER;
		}

		if (!interactive()) {
			fill = Draw.alpha(fill, 120);
		}

		Draw.outlined(graphics, x, y, width, height, MenuTheme.RADIUS_CARD, fill,
			on ? MenuTheme.ACCENT : MenuTheme.PANEL_BORDER);

		String shown = Draw.trim(font, label, width - 16);
		int color = on ? MenuTheme.TEXT : MenuTheme.TEXT_SOFT;
		graphics.drawString(font, shown, x + 8, Draw.textY(font, y, height), color, false);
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
