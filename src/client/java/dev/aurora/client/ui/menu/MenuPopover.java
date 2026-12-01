package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Small config menu anchored under the rail's hamburger button.
 *
 * <p>Text-only on purpose: the menu is five developer/support actions, and a
 * hand-drawn icon set for them would cost more code than the panel itself. The
 * popover is drawn inside the window bounds and flips above the button when
 * there is no room below.</p>
 */
public final class MenuPopover {
	private static final int WIDTH = 196;
	private static final int ROW_HEIGHT = 28;
	private static final int PAD = 6;
	private static final int PATH_HEIGHT = 18;
	private static final int ITEM_GAP = 1;

	/** One action row. */
	public record Item(String label, Runnable action) {
	}

	private final Item[] items;
	private final String path;
	private int x;
	private int y;
	private int height;
	private float open;
	private boolean visible;
	private int hovered = -1;

	public MenuPopover(List<Item> items, String path) {
		this.items = items.toArray(new Item[0]);
		this.path = path;
		this.height = PAD * 2 + items.size() * (ROW_HEIGHT + ITEM_GAP) - ITEM_GAP + PATH_HEIGHT;
	}

	public boolean isOpen() {
		return visible;
	}

	public void toggle(int anchorX, int anchorY, int panelX, int panelY, int panelWidth, int panelHeight) {
		if (visible) {
			close();
			return;
		}

		visible = true;
		open = 0.0F;
		hovered = -1;
		x = Math.max(panelX + 4, Math.min(panelX + panelWidth - WIDTH - 4, anchorX));
		y = anchorY;

		if (y + height > panelY + panelHeight - 4) {
			y = Math.max(panelY + 4, anchorY - height - 30);
		}
	}

	public void close() {
		visible = false;
		open = 0.0F;
		hovered = -1;
	}

	public void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds) {
		if (!visible) {
			return;
		}

		open = Draw.approach(open, 1.0F, 18.0F, deltaSeconds);
		float alpha = Draw.smoothstep(open);
		Font font = MenuFont.regular();
		int slide = Math.round((1.0F - alpha) * -6.0F);

		Draw.shadow(graphics, x, y + slide, WIDTH, height, MenuTheme.RADIUS_PANEL, 3);
		Draw.outlined(graphics, x, y + slide, WIDTH, height, MenuTheme.RADIUS_PANEL,
			Draw.fade(MenuTheme.PANEL, alpha), Draw.fade(MenuTheme.PANEL_EDGE, alpha));

		hovered = -1;
		int rowY = y + slide + PAD;

		for (int index = 0; index < items.length; index++) {
			boolean over = mouseX >= x + PAD && mouseX < x + WIDTH - PAD
				&& mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;

			if (over) {
				hovered = index;
				Draw.roundedRect(graphics, x + PAD, rowY, WIDTH - PAD * 2, ROW_HEIGHT,
					MenuTheme.RADIUS_ROW, Draw.fade(MenuTheme.ROW_HOVER, alpha));
			}

			graphics.drawString(font, Draw.trim(font, items[index].label(), WIDTH - PAD * 3),
				x + PAD + 10, Draw.textY(font, rowY, ROW_HEIGHT),
				Draw.fade(over ? MenuTheme.TEXT : MenuTheme.TEXT_SOFT, alpha), false);
			rowY += ROW_HEIGHT + ITEM_GAP;
		}

		int pathY = y + slide + height - PAD - PATH_HEIGHT;
		Draw.hairline(graphics, x + PAD + 4, pathY - 4, WIDTH - PAD * 2 - 8,
			Draw.fade(MenuTheme.DIVIDER, alpha));
		graphics.drawString(font, Draw.trim(font, path, WIDTH - PAD * 2 - 12), x + PAD + 6,
			pathY + 4, Draw.fade(MenuTheme.MUTED, alpha), false);
	}

	/** Returns true when the click belongs to the popover, open or closed. */
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (!visible) {
			return false;
		}

		if (button != 0) {
			return true;
		}

		if (mouseX < x || mouseX >= x + WIDTH || mouseY < y || mouseY >= y + height) {
			close();
			return true;
		}

		int index = (int) ((mouseY - y - PAD) / (ROW_HEIGHT + ITEM_GAP));

		if (index >= 0 && index < items.length) {
			Runnable action = items[index].action();
			close();

			try {
				action.run();
			} catch (Throwable throwable) {
				dev.aurora.Aurora.LOGGER.error("Menu action failed", throwable);
			}
		}

		return true;
	}

	public boolean isOver(double mouseX, double mouseY) {
		return visible && mouseX >= x && mouseX < x + WIDTH && mouseY >= y && mouseY < y + height;
	}

	/** Resolves a key once, so the popover does not touch the language map per frame. */
	public static String text(String key) {
		return Component.translatable(key).getString();
	}
}
