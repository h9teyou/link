package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Label plus a colour swatch; clicking the row opens the picker overlay. */
public final class ColorRow extends MenuWidget {
	private static final int SWATCH_WIDTH = 34;
	private static final int SWATCH_HEIGHT = 16;

	private final String label;
	private final IntSupplier getter;
	private final IntConsumer setter;
	private final Consumer<ColorRow> opener;
	private int lastColor = Integer.MIN_VALUE;
	private String hex = "";

	public ColorRow(String labelKey, IntSupplier getter, IntConsumer setter, Consumer<ColorRow> opener) {
		this.label = Component.translatable(labelKey).getString();
		this.getter = getter;
		this.setter = setter;
		this.opener = opener;
	}

	public int color() {
		return getter.getAsInt();
	}

	public IntConsumer setter() {
		return setter;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds) {
		Font font = MenuFont.regular();
		boolean hovered = interactive() && isOver(mouseX, mouseY);

		if (hovered) {
			Draw.roundedRect(graphics, x, y, width, height, MenuTheme.RADIUS_CARD, MenuTheme.SURFACE_HOVER);
		} else {
			Draw.roundedRect(graphics, x, y, width, height, MenuTheme.RADIUS_CARD, MenuTheme.SURFACE);
		}

		int color = getter.getAsInt();

		if (color != lastColor) {
			lastColor = color;
			hex = String.format("#%06X", color & 0xFFFFFF);
		}

		boolean showHex = width >= 180;
		int reserved = SWATCH_WIDTH + (showHex ? 90 : 24);
		String shownLabel = Draw.trim(font, label, width - reserved);
		graphics.drawString(font, shownLabel, x + 10, Draw.textY(font, y, height),
			hovered ? MenuTheme.TEXT_ON_DARK : interactive() ? MenuTheme.TEXT : MenuTheme.DIM, false);

		if (showHex) {
			graphics.drawString(font, hex, x + width - SWATCH_WIDTH - 18 - font.width(hex),
				Draw.textY(font, y, height), hovered ? 0xFFD8D3CA : MenuTheme.MUTED, false);
		}

		int swatchX = x + width - SWATCH_WIDTH - 10;
		int swatchY = y + (height - SWATCH_HEIGHT) / 2;
		// A translucent dark edge keeps white and black swatches visible on the
		// light row; the window border colour disappears on light surfaces.
		Draw.outlined(graphics, swatchX, swatchY, SWATCH_WIDTH, SWATCH_HEIGHT, SWATCH_HEIGHT / 2,
			0xFF000000 | (color & 0xFFFFFF), hovered ? 0xFF5C574F : 0x33000000);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (!interactive() || button != 0 || !isOver(mouseX, mouseY)) {
			return false;
		}

		opener.accept(this);
		UiSound.click();
		return true;
	}
}
