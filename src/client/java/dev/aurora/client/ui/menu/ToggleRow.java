package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Label plus a pill switch; the whole row is clickable. */
public final class ToggleRow extends MenuWidget {
	private static final int SWITCH_WIDTH = 30;
	private static final int SWITCH_HEIGHT = 17;
	private static final int KNOB = 13;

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
		boolean on = getter.getAsBoolean();

		if (hovered) {
			Draw.roundedRect(graphics, x, y, width, height, MenuTheme.RADIUS_CARD, MenuTheme.SURFACE_HOVER);
		} else if (on) {
			Draw.roundedRect(graphics, x, y, width, height, MenuTheme.RADIUS_CARD, MenuTheme.ENABLED);
		} else {
			Draw.roundedRect(graphics, x, y, width, height, MenuTheme.RADIUS_CARD, MenuTheme.SURFACE);
		}

		int textColor = hovered ? MenuTheme.TEXT_ON_DARK : interactive() ? MenuTheme.TEXT : MenuTheme.DIM;
		String shownLabel = Draw.trim(font, label, width - SWITCH_WIDTH - 24);
		graphics.drawString(font, shownLabel, x + 10, Draw.textY(font, y, height), textColor, false);

		float target = on ? 1.0F : 0.0F;

		if (knob < 0.0F) {
			knob = target;
		} else {
			knob += (target - knob) * Math.min(1.0F, deltaSeconds * 18.0F);
		}

		int trackX = x + width - SWITCH_WIDTH - 10;
		int trackY = y + (height - SWITCH_HEIGHT) / 2;
		int trackColor = on ? MenuTheme.TRACK_ON : MenuTheme.TRACK;

		if (hovered) {
			trackColor = on ? 0xFF8F897E : 0xFF57524A;
		}

		if (!interactive()) {
			trackColor = Draw.alpha(trackColor, 150);
		}

		Draw.roundedRect(graphics, trackX, trackY, SWITCH_WIDTH, SWITCH_HEIGHT, SWITCH_HEIGHT / 2, trackColor);

		int knobX = trackX + 2 + Math.round((SWITCH_WIDTH - KNOB - 4) * knob);
		int knobColor = interactive() ? 0xFFFFFFFF : 0xFFE2DDD4;
		Draw.circle(graphics, knobX + KNOB / 2, trackY + SWITCH_HEIGHT / 2, KNOB / 2, knobColor);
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
