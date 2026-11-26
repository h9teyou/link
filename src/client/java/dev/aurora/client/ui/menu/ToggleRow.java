package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Label plus a flat switch; the whole row is clickable. */
public final class ToggleRow extends MenuWidget {
	private static final int SWITCH_WIDTH = 30;
	private static final int SWITCH_HEIGHT = 16;
	private static final int KNOB = 12;

	private final String label;
	private final BooleanSupplier getter;
	private final Consumer<Boolean> setter;

	private float knob = -1.0F;

	public ToggleRow(String labelKey, BooleanSupplier getter, Consumer<Boolean> setter) {
		this.label = Component.translatable(labelKey).getString();
		this.getter = getter;
		this.setter = setter;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds) {
		Font font = MenuFont.regular();
		boolean hovered = interactive() && isOver(mouseX, mouseY);

		if (hovered) {
			Draw.roundedRect(graphics, x, y, width, height, MenuTheme.RADIUS_CARD, MenuTheme.SURFACE_HOVER);
		}

		String shownLabel = Draw.trim(font, label, width - SWITCH_WIDTH - 30);
		graphics.drawString(font, shownLabel, x + 10, Draw.textY(font, y, height),
			interactive() ? MenuTheme.TEXT : MenuTheme.DIM, false);

		boolean on = getter.getAsBoolean();
		float target = on ? 1.0F : 0.0F;

		if (knob < 0.0F) {
			knob = target;
		} else {
			knob += (target - knob) * Math.min(1.0F, deltaSeconds * 18.0F);
		}

		int trackX = x + width - SWITCH_WIDTH - 10;
		int trackY = y + (height - SWITCH_HEIGHT) / 2;
		int trackColor = Draw.mix(MenuTheme.TRACK, MenuTheme.ACCENT, knob);

		if (!interactive()) {
			trackColor = Draw.alpha(trackColor, 110);
		}

		Draw.roundedRect(graphics, trackX, trackY, SWITCH_WIDTH, SWITCH_HEIGHT, 3, trackColor);
		int knobX = trackX + 2 + Math.round((SWITCH_WIDTH - KNOB - 4) * knob);
		int knobColor = interactive() ? MenuTheme.TEXT : MenuTheme.MUTED;
		Draw.roundedRect(graphics, knobX, trackY + 2, KNOB, KNOB, 2, knobColor);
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
