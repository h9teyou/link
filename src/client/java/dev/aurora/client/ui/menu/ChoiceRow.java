package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Label plus a previous/next selector on one flat row.
 *
 * <p>The field is a faint tint rather than an outlined pill: the window already
 * has an edge, and a second outline per row turns the tab into a grid of boxes.
 * The arrows keep their own hover so the two targets are discoverable without
 * drawing chrome around them.</p>
 */
public final class ChoiceRow<T> extends MenuWidget {
	private static final int CONTROL_HEIGHT = 18;
	private static final int CONTROL_MAX_WIDTH = 156;
	private static final int CONTROL_MIN_WIDTH = 96;
	private static final int ARROW_WIDTH = 18;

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
	public String searchText() {
		return label;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds) {
		Font font = MenuFont.regular();
		boolean hovered = interactive() && isOver(mouseX, mouseY);
		float amount = hoverAmount(deltaSeconds, hovered);

		rowSurface(graphics, 0, deltaSeconds);

		int controlWidth = controlWidth();
		int controlX = x + width - controlWidth - 10;
		int controlY = y + (height - CONTROL_HEIGHT) / 2;
		String shownLabel = Draw.trim(font, label, width - controlWidth - 30);
		graphics.drawString(font, shownLabel, x + 10, Draw.textY(font, y, height),
			interactive() ? Draw.mix(MenuTheme.TEXT_SOFT, MenuTheme.TEXT, amount) : MenuTheme.DIM, false);

		Draw.roundedRect(graphics, controlX, controlY, controlWidth, CONTROL_HEIGHT, MenuTheme.RADIUS_ROW,
			Draw.mix(0x0CFFFFFF, 0x1CFFFFFF, amount));

		int index = currentIndex();
		int textY = controlY + (CONTROL_HEIGHT - font.lineHeight) / 2;
		int idle = interactive() ? MenuTheme.MUTED : MenuTheme.DIM;
		int leftColor = interactive() && overArrow(mouseX, mouseY, controlX) ? MenuTheme.TEXT : idle;
		int rightColor = interactive() && overArrow(mouseX, mouseY, controlX + controlWidth - ARROW_WIDTH)
			? MenuTheme.TEXT : idle;

		graphics.drawString(font, "<", controlX + 7, textY, leftColor, false);
		graphics.drawString(font, ">", controlX + controlWidth - 13, textY, rightColor, false);

		String trimmed = Draw.trim(font, choiceLabels[index], controlWidth - ARROW_WIDTH * 2 - 4);
		graphics.drawString(font, trimmed, controlX + (controlWidth - font.width(trimmed)) / 2, textY,
			interactive() ? MenuTheme.TEXT : MenuTheme.DIM, false);
	}

	private int controlWidth() {
		return Math.min(CONTROL_MAX_WIDTH, Math.max(CONTROL_MIN_WIDTH, width - 110));
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (!interactive() || button != 0 || !isOver(mouseX, mouseY)) {
			return false;
		}

		int controlX = x + width - controlWidth() - 10;

		if (overArrow(mouseX, mouseY, controlX)) {
			cycle(-1);
			UiSound.click();
			return true;
		}

		if (overArrow(mouseX, mouseY, controlX + controlWidth() - ARROW_WIDTH)) {
			cycle(1);
			UiSound.click();
			return true;
		}

		return false;
	}

	private boolean overArrow(double mouseX, double mouseY, int arrowX) {
		int controlY = y + (height - CONTROL_HEIGHT) / 2;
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
		int next = Math.floorMod(currentIndex() + direction, choices.size());
		setter.accept(choices.get(next).value());
	}

	public record Choice<T>(T value, String labelKey) {
	}
}
