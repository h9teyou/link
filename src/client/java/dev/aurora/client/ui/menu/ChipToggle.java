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
	public String searchText() {
		return label;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds) {
		Font font = MenuFont.regular();
		boolean hovered = interactive() && isOver(mouseX, mouseY);
		float amount = hoverAmount(deltaSeconds, hovered);
		boolean on = getter.getAsBoolean();

		int fill;
		int textColor;

		if (!interactive()) {
			fill = 0x05FFFFFF;
			textColor = MenuTheme.DIM;
		} else if (on) {
			fill = Draw.mix(0x16FFFFFF, 0x22FFFFFF, amount);
			textColor = MenuTheme.TEXT;
		} else {
			fill = Draw.mix(0x06FFFFFF, 0x12FFFFFF, amount);
			textColor = Draw.mix(MenuTheme.MUTED, MenuTheme.TEXT_SOFT, amount);
		}

		Draw.roundedRect(graphics, x, y, width, height, MenuTheme.RADIUS_CHIP, fill);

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
