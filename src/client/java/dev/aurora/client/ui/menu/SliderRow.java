package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Function;

/** Label, live value and a thin draggable track. */
public final class SliderRow extends MenuWidget {
	private static final int TRACK_HEIGHT = 3;
	private static final int KNOB = 4;

	private final String label;
	private final double minimum;
	private final double maximum;
	private final double step;
	private final DoubleSupplier getter;
	private final DoubleConsumer setter;
	private final Function<Double, String> format;

	private boolean dragging;
	private float knob = -1.0F;
	private double lastShown = Double.NaN;
	private String shown = "";

	public SliderRow(String labelKey, double minimum, double maximum, double step, DoubleSupplier getter,
			DoubleConsumer setter, Function<Double, String> format) {
		this.label = Component.translatable(labelKey).getString();
		this.minimum = minimum;
		this.maximum = maximum;
		this.step = step;
		this.getter = getter;
		this.setter = setter;
		this.format = format;
	}

	@Override
	public String searchText() {
		return label;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds) {
		Font font = MenuFont.regular();
		boolean hovered = interactive() && isOver(mouseX, mouseY);
		float amount = hoverAmount(deltaSeconds, hovered || dragging);

		rowSurface(graphics, 0, deltaSeconds);

		double value = getter.getAsDouble();
		double clamped = Math.max(minimum, Math.min(maximum, value));
		float target = maximum <= minimum ? 0.0F : (float) ((clamped - minimum) / (maximum - minimum));

		if (knob < 0.0F) {
			knob = target;
		} else {
			knob = Draw.approach(knob, target, 30.0F, deltaSeconds);
		}

		if (value != lastShown) {
			lastShown = value;
			shown = format.apply(value);
		}

		int labelColor = interactive() ? Draw.mix(MenuTheme.TEXT_SOFT, MenuTheme.TEXT, amount) : MenuTheme.DIM;
		int valueColor = interactive() ? Draw.mix(MenuTheme.MUTED, MenuTheme.TEXT_SOFT, amount) : MenuTheme.DIM;
		String shownLabel = Draw.trim(font, label, width - 74);
		graphics.drawString(font, shownLabel, x + 10, y + 4, labelColor, false);
		graphics.drawString(font, shown, x + width - 10 - font.width(shown), y + 4, valueColor, false);

		int trackX = x + 10;
		int trackY = y + height - 8;
		int trackWidth = Math.max(1, width - 20);
		int trackColor = Draw.mix(MenuTheme.TRACK, MenuTheme.TRACK_HOVER, amount);

		if (!interactive()) {
			trackColor = Draw.alpha(trackColor, 110);
		}

		Draw.roundedRect(graphics, trackX, trackY, trackWidth, TRACK_HEIGHT, TRACK_HEIGHT / 2, trackColor);

		int knobX = trackX + Math.round(trackWidth * knob);
		int fillWidth = Math.max(0, knobX - trackX);

		if (fillWidth > 0 && interactive()) {
			Draw.roundedRect(graphics, trackX, trackY, fillWidth, TRACK_HEIGHT, TRACK_HEIGHT / 2, MenuTheme.ACCENT);
		}

		int knobColor = interactive() ? MenuTheme.KNOB : MenuTheme.DIM;
		Draw.circle(graphics, knobX, trackY + TRACK_HEIGHT / 2, KNOB, knobColor);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (!interactive() || button != 0 || !isOver(mouseX, mouseY)) {
			return false;
		}

		dragging = true;
		apply(mouseX);
		UiSound.click();
		return true;
	}

	@Override
	public void mouseDragged(double mouseX, double mouseY) {
		if (dragging) {
			apply(mouseX);
		}
	}

	@Override
	public void mouseReleased(double mouseX, double mouseY) {
		dragging = false;
	}

	private void apply(double mouseX) {
		int trackX = x + 10;
		int trackWidth = Math.max(1, width - 20);
		double t = Math.max(0.0D, Math.min(1.0D, (mouseX - trackX) / trackWidth));
		double raw = minimum + t * (maximum - minimum);
		double snapped = step <= 0.0D ? raw : Math.round(raw / step) * step;
		setter.accept(Math.max(minimum, Math.min(maximum, snapped)));
	}
}
