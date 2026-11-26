package dev.aurora.client.ui.menu;

import dev.aurora.Aurora;
import dev.aurora.client.mixin.FontAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.resources.ResourceLocation;

/**
 * The menu typeface.
 *
 * <p>Aurora ships IBM Plex Sans (SIL OFL, see {@code assets/aurora/font/ofl.txt})
 * as a resource-pack font instead of using the vanilla pixel font. A
 * proportional grotesque is what makes the menu read as a modern interface
 * rather than a Minecraft screen, and it carries the Cyrillic strings too.</p>
 *
 * <p>The {@link Font} is rebuilt when a resource reload replaces the font set,
 * and every failure falls back to the vanilla font, so a missing or broken
 * asset can never leave the menu unreadable.</p>
 */
public final class MenuFont {
	private static final ResourceLocation REGULAR_ID = Aurora.id("ui");
	private static final ResourceLocation BOLD_ID = Aurora.id("ui_bold");

	private static Font regular;
	private static Font bold;
	private static FontSet regularSet;
	private static FontSet boldSet;
	private static boolean unavailable;

	private MenuFont() {
	}

	public static Font regular() {
		FontSet set = fontSet(REGULAR_ID);

		if (set == null) {
			return Minecraft.getInstance().font;
		}

		if (set != regularSet) {
			regularSet = set;
			regular = new Font(ignored -> set, false);
		}

		return regular;
	}

	public static Font bold() {
		FontSet set = fontSet(BOLD_ID);

		if (set == null) {
			return Minecraft.getInstance().font;
		}

		if (set != boldSet) {
			boldSet = set;
			bold = new Font(ignored -> set, false);
		}

		return bold;
	}

	private static FontSet fontSet(ResourceLocation id) {
		if (unavailable) {
			return null;
		}

		try {
			FontSet set = ((FontAccessor) Minecraft.getInstance().font).aurora$getFontSet(id);
			return set != null && id.equals(set.name()) ? set : null;
		} catch (Throwable throwable) {
			unavailable = true;
			Aurora.LOGGER.warn("Custom UI font {} is unavailable; using the vanilla font", id, throwable);
			return null;
		}
	}
}
