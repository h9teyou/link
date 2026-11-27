package dev.aurora.client.ui.menu;

/**
 * Palette and metrics for the Aurora menu.
 *
 * <p>The menu is a centred graphite-glass window over a lightly blurred world.
 * Controls stay light so they read as raised cards on the dark surface, while
 * the window chrome and tab rail use the same charcoal ink as the rest of the
 * interface. Every colour lives here so the screen can be rethemed without
 * touching layout code.</p>
 */
public final class MenuTheme {
	private MenuTheme() {
	}

	// Window chrome.
	public static final int WINDOW_TOP = 0xF21E1D1B;
	public static final int WINDOW_BOTTOM = 0xF2181716;
	public static final int WINDOW_BORDER = 0x33FFFFFF;
	public static final int WINDOW_SHADOW = 0x66000000;
	public static final int WINDOW_DIVIDER = 0x1AFFFFFF;
	public static final int WINDOW_VEIL = 0x33000000;
	public static final int TAB_HOVER = 0x22FFFFFF;
	public static final int TAB_TEXT = 0xFFB8B2A9;

	// Popup surface (the colour picker is the only raised surface left).
	public static final int PANEL_TOP = 0xFFF8F6F2;
	public static final int PANEL_BORDER = 0xFFE4DFD6;

	// Ink. The menu has no hue accent: charcoal does the work of blue.
	public static final int ACCENT = 0xFF2C2A27;
	public static final int ACCENT_LIGHT = 0xFF4A4640;

	// Text.
	public static final int TEXT = 0xFF23211E;
	public static final int TEXT_SOFT = 0xFF4F4B45;
	public static final int MUTED = 0xFF8B857B;
	public static final int DIM = 0xFFB6B0A6;
	public static final int TEXT_ON_DARK = 0xFFF8F6F2;

	// Surfaces.
	public static final int SURFACE = 0xFFF1EEE8;
	public static final int SURFACE_HOVER = 0xFF3A3733;
	public static final int ENABLED = 0xFFE8E4DC;
	public static final int TRACK = 0xFFDCD7CE;
	public static final int TRACK_ON = 0xFFC9C3B8;

	// Scrollbar.
	public static final int SCROLL_TRACK = 0x1AFFFFFF;
	public static final int SCROLL_THUMB = 0x66FFFFFF;

	// Fully rounded pills: every control is at least as round as it is tall.
	public static final int RADIUS_WINDOW = 20;
	public static final int RADIUS_PANEL = 22;
	public static final int RADIUS_CARD = 15;

	public static final float OPEN_SECONDS = 0.24F;
}
