package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Label plus a previous/next selector, used for crosshair shapes.
 *
 * <p>In a narrow column the control moves under the label and takes the full
 * width; in a wide row it sits on the right. The stacked form is what keeps the
 * label readable at column widths below 200 px.</p>
 */
public final class ChoiceRow<T> extends MenuWidget {
	private static final int CONTROL_HEIGHT = 20;
	private static final int COMPACT_CONTROL_WIDTH = 148;
	private static final int ARROW_WIDTH = 20;
	private static final int STACKED_THRESHOLD = 34;

	private final String label;
	private final List<Choice<T>> choices;
	private final String[] choiceLabels;
	private final Supplier<T> getter;
	private final Consumer<T> setter;

	public ChoiceRow(String labelKey, List<Choice<T>> choices, Supplier<T> getter, Consumer<T> setter) {
		this.label = Component.translatable(labelKey).getString();
		this.choices = choices;
		this.choiceLabels = new String[choices.size()];

		for (int index = 0; index < choices.size(); index++) {
			choiceLabels[index] = Component.translatable(choices.get(index).labelKey()).getString();
		}

		this.getter = getter;
		this.setter = setter;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds) {
		Font font = MenuFont.regular();
		boolean hovered = interactive() && isOver(mouseX, mouseY);
		boolean stacked = stacked();

		if (hovered) {
			Draw.roundedRect(graphics, x, y, width, height, MenuTheme.RADIUS_CARD, MenuTheme.SURFACE_HOVER);
		} else {
			Draw.roundedRect(graphics, x, y, width, height, MenuTheme.RADIUS_CARD, MenuTheme.SURFACE);
		}

		int labelColor = hovered ? MenuTheme.TEXT_ON_DARK : interactive() ? MenuTheme.TEXT : MenuTheme.DIM;

		if (stacked) {
			String shownLabel = Draw.trim(font, label, width - 24);
			graphics.drawString(font, shownLabel, x + 12, y + 4, labelColor, false);
		} else {
			String shownLabel = Draw.trim(font, label, width - controlWidth() - 30);
			graphics.drawString(font, shownLabel, x + 12, Draw.textY(font, y, height), labelColor, false);
		}

		int controlX = controlX();
		int controlY = controlY();
		int controlWidth = controlWidth();
		int controlFill = MenuTheme.PANEL_TOP;
		int controlBorder = hovered ? 0xFF8F897E : MenuTheme.PANEL_BORDER;
		Draw.outlined(graphics, controlX, controlY, controlWidth, CONTROL_HEIGHT, CONTROL_HEIGHT / 2,
			controlFill, controlBorder);

		int index = currentIndex();
		boolean leftHovered = isOverArrow(mouseX, mouseY, controlX);
		boolean rightHovered = isOverArrow(mouseX, mouseY, controlX + controlWidth - ARROW_WIDTH);
		int arrowColor = interactive() ? MenuTheme.MUTED : MenuTheme.DIM;
		int leftColor = leftHovered && interactive() ? MenuTheme.TEXT : arrowColor;
		int rightColor = rightHovered && interactive() ? MenuTheme.TEXT : arrowColor;

		int textY = controlY + (CONTROL_HEIGHT - font.lineHeight) / 2;
		graphics.drawString(font, "<", controlX + 8, textY, leftColor, false);
		graphics.drawString(font, ">", controlX + controlWidth - 13, textY, rightColor, false);

		String trimmed = Draw.trim(font, choiceLabels[index], controlWidth - ARROW_WIDTH * 2 - 6);
		graphics.drawString(font, trimmed, controlX + (controlWidth - font.width(trimmed)) / 2, textY,
			interactive() ? MenuTheme.TEXT : MenuTheme.DIM, false);
	}

	private boolean stacked() {
		return height >= STACKED_THRESHOLD;
	}

	private int controlWidth() {
		if (stacked()) {
			return Math.max(1, width - 24);
		}

		return Math.min(COMPACT_CONTROL_WIDTH, Math.max(104, width - 90));
	}

	private int controlX() {
		return stacked() ? x + 12 : x + width - controlWidth() - 12;
	}

	private int controlY() {
		return stacked() ? y + height - CONTROL_HEIGHT - 4 : y + (height - CONTROL_HEIGHT) / 2;
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (!interactive() || button != 0 || !isOver(mouseX, mouseY)) {
			return false;
		}

		int controlX = controlX();
		int controlWidth = controlWidth();

		if (isOverArrow(mouseX, mouseY, controlX)) {
			cycle(-1);
			UiSound.click();
			return true;
		}

		if (isOverArrow(mouseX, mouseY, controlX + controlWidth - ARROW_WIDTH)) {
			cycle(1);
			UiSound.click();
			return true;
		}

		return false;
	}

	private boolean isOverArrow(double mouseX, double mouseY, int arrowX) {
		int controlY = controlY();
		return mouseX >= arrowX && mouseX < arrowX + ARROW_WIDTH
			&& mouseY >= controlY && mouseY < controlY + CONTROL_HEIGHT;
	}

	private int currentIndex() {
		T value = getter.get();

		for (int index = 0; index < choices.size(); index++) {
			if (choices.get(index).value().equals(value)) {
				return index;
			}
		}

		return 0;
	}

	private void cycle(int direction) {
		int size = choices.size();
		int next = Math.floorMod(currentIndex() + direction, size);
		setter.accept(choices.get(next).value());
	}

	public record Choice<T>(T value, String labelKey) {
	}
}
