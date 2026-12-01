package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Label plus a quiet "Open" affordance for rows that leave the window.
 *
 * <p>It is deliberately not a button: the row keeps the same flat surface as a
 * toggle, so a list of settings does not turn into a stack of controls. The
 * only extra cue is the muted verb and its chevron, which appear on hover.</p>
 */
public final class ActionRow extends MenuWidget {
	private static final String CHEVRON = ">";

	private final String label;
	private final String open;
	private final Runnable action;

	public ActionRow(String labelKey, Runnable action) {
		this.label = Component.translatable(labelKey).getString();
		this.open = Component.translatable("menu.aurora.open").getString();
		this.action = action;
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

		int textColor = interactive() ? Draw.mix(MenuTheme.TEXT_SOFT, MenuTheme.TEXT, amount) : MenuTheme.DIM;
		graphics.drawString(font, Draw.trim(font, label, width - 60), x + 10, Draw.textY(font, y, height),
			textColor, false);

		int actionColor = interactive() ? Draw.mix(MenuTheme.MUTED, MenuTheme.ACCENT, amount) : MenuTheme.DIM;
		int openWidth = font.width(open);
		int openX = x + width - 10 - openWidth - 8;
		graphics.drawString(font, open, openX, Draw.textY(font, y, height), actionColor, false);
		graphics.drawString(font, CHEVRON, openX + openWidth + 3, Draw.textY(font, y, height), actionColor, false);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (!interactive() || button != 0 || !isOver(mouseX, mouseY)) {
			return false;
		}

		action.run();
		UiSound.click();
		return true;
	}
}
