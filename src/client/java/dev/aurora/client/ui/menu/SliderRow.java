package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Function;

/** Label, live value and a thin draggable track. */
public final class SliderRow extends MenuWidget {
	private static final int TRACK_HEIGHT = 4;
	private static final int KNOB = 10;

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
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds) {
		Font font = MenuFont.regular();
		boolean hovered = interactive() && isOver(mouseX, mouseY);

		boolean dark = hovered || dragging;

		if (dark) {
			Draw.roundedRect(graphics, x, y, width, height, MenuTheme.RADIUS_CARD, MenuTheme.SURFACE_HOVER);
		} else {
			Draw.roundedRect(graphics, x, y, width, height, MenuTheme.RADIUS_CARD, MenuTheme.SURFACE);
		}

		double value = getter.getAsDouble();
		double clamped = Math.max(minimum, Math.min(maximum, value));
		float target = maximum <= minimum ? 0.0F : (float) ((clamped - minimum) / (maximum - minimum));

		if (knob < 0.0F) {
			knob = target;
		} else {
			knob += (target - knob) * Math.min(1.0F, deltaSeconds * 22.0F);
		}

		if (value != lastShown) {
			lastShown = value;
			shown = format.apply(value);
		}

		int labelColor = dark ? MenuTheme.TEXT_ON_DARK : interactive() ? MenuTheme.TEXT : MenuTheme.DIM;
		int valueColor = dark ? 0xFFD8D3CA : interactive() ? MenuTheme.TEXT_SOFT : MenuTheme.DIM;
		String shownLabel = Draw.trim(font, label, width - 90);
		graphics.drawString(font, shownLabel, x + 12, y + 5, labelColor, false);
		graphics.drawString(font, shown, x + width - 12 - font.width(shown), y + 5, valueColor, false);

		int trackX = x + 12;
		int trackY = y + height - 9;
		int trackWidth = Math.max(1, width - 24);
		int trackColor = dark ? 0xFF5C574F : interactive() ? MenuTheme.TRACK : Draw.alpha(MenuTheme.TRACK, 140);
		Draw.roundedRect(graphics, trackX, trackY, trackWidth, TRACK_HEIGHT, TRACK_HEIGHT / 2, trackColor);

		int knobX = trackX + Math.round(trackWidth * knob);
		int fillWidth = Math.max(0, knobX - trackX);

		if (fillWidth > 0 && interactive()) {
			Draw.roundedRect(graphics, trackX, trackY, fillWidth, TRACK_HEIGHT, TRACK_HEIGHT / 2,
				dark ? MenuTheme.TEXT_ON_DARK : MenuTheme.ACCENT);
		}

		int knobColor = interactive() ? 0xFFFFFFFF : 0xFFE2DDD4;
		Draw.circle(graphics, knobX, trackY + TRACK_HEIGHT / 2, KNOB / 2, knobColor);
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
		int trackX = x + 12;
		int trackWidth = Math.max(1, width - 24);
		double t = Math.max(0.0D, Math.min(1.0D, (mouseX - trackX) / trackWidth));
		double raw = minimum + t * (maximum - minimum);
		double snapped = step <= 0.0D ? raw : Math.round(raw / step) * step;
		setter.accept(Math.max(minimum, Math.min(maximum, snapped)));
	}
}
