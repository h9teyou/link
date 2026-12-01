package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Label plus a switch on a flat row; the whole row is clickable. */
public final class ToggleRow extends MenuWidget {
	private static final int TRACK_WIDTH = 28;
	private static final int TRACK_HEIGHT = 16;
	private static final int KNOB = 6;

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
	public String searchText() {
		return label;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds) {
		Font font = MenuFont.regular();
		boolean hovered = interactive() && isOver(mouseX, mouseY);
		float amount = hoverAmount(deltaSeconds, hovered);
		boolean on = getter.getAsBoolean();

		rowSurface(graphics, on ? MenuTheme.ROW_ON : 0, deltaSeconds);

		int textColor = interactive() ? Draw.mix(MenuTheme.TEXT_SOFT, MenuTheme.TEXT, amount) : MenuTheme.DIM;
		String shownLabel = Draw.trim(font, label, width - TRACK_WIDTH - 26);
		graphics.drawString(font, shownLabel, x + 10, Draw.textY(font, y, height), textColor, false);

		float target = on ? 1.0F : 0.0F;

		if (knob < 0.0F) {
			knob = target;
		} else {
			knob = Draw.approach(knob, target, 26.0F, deltaSeconds);
		}

		int trackX = x + width - TRACK_WIDTH - 10;
		int trackY = y + (height - TRACK_HEIGHT) / 2;
		int trackColor = on
			? MenuTheme.TRACK_ON
			: Draw.mix(MenuTheme.TRACK, MenuTheme.TRACK_HOVER, amount);

		if (!interactive()) {
			trackColor = Draw.alpha(trackColor, 110);
		}

		Draw.roundedRect(graphics, trackX, trackY, TRACK_WIDTH, TRACK_HEIGHT, TRACK_HEIGHT / 2, trackColor);

		int travel = TRACK_WIDTH - KNOB * 2 - 4;
		int knobX = trackX + 2 + Math.round(travel * knob);
		int knobColor = !interactive() ? MenuTheme.DIM : on ? MenuTheme.KNOB_ON : MenuTheme.KNOB_OFF;
		Draw.circle(graphics, knobX + KNOB, trackY + TRACK_HEIGHT / 2, KNOB, knobColor);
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
