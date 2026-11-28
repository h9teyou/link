package dev.aurora.client.ui.menu;

/**
 * Palette and metrics for the Aurora menu.
 *
 * <p>The menu is a compact graphite panel over a lightly blurred world. It has
 * no hue accent and no raised cards: rows are flat, separated by spacing rather
 * than borders, and the only bright element is the control that is on. That
 * keeps a 480×320 window readable without turning it into a wall of boxes.</p>
 *
 * <p>Every colour lives here so the screen can be rethemed without touching
 * layout code.</p>
 */
public final class MenuTheme {
	private MenuTheme() {
	}

	// Window chrome. One flat surface plus a one pixel edge: a gradient on a
	// panel this size reads as a smudge, not as depth.
	public static final int WINDOW = 0xF41A1917;
	public static final int WINDOW_EDGE = 0x26FFFFFF;
	public static final int WINDOW_INNER_LIGHT = 0x0FFFFFFF;
	public static final int WINDOW_VEIL = 0x50000000;
	public static final int RAIL_LINE = 0x10FFFFFF;
	public static final int RAIL_INDICATOR = 0xFFE9E5DE;

	// Row states. Every surface is one pass, so these stay low: hover is a
	// whisper of white and "on" is half of that.
	public static final int ROW_HOVER = 0x14FFFFFF;
	public static final int ROW_ON = 0x0AFFFFFF;

	// Ink.
	public static final int TEXT = 0xFFF3F0EA;
	public static final int TEXT_SOFT = 0xFFC6C1B8;
	public static final int MUTED = 0xFF8B857C;
	public static final int DIM = 0xFF5B564F;
	public static final int TEXT_ON_ACCENT = 0xFF1A1917;

	// Controls. The accent is light-on-dark, not a hue.
	public static final int ACCENT = 0xFFEDE9E2;
	public static final int ACCENT_HOVER = 0xFFFFFFFF;
	public static final int TRACK = 0x22FFFFFF;
	public static final int TRACK_HOVER = 0x33FFFFFF;
	public static final int TRACK_ON = 0xFFEDE9E2;
	public static final int KNOB = 0xFFF7F4EE;
	public static final int KNOB_ON = 0xFF1A1917;
	public static final int KNOB_OFF = 0xFF8B857C;

	// Raised surface, used by the colour picker overlay.
	public static final int PANEL = 0xFF232120;
	public static final int PANEL_EDGE = 0x30FFFFFF;

	// Scrollbar. The thumb is the only affordance that says "there is more";
	// at 2 px and 24 % white it was invisible on a dark panel.
	public static final int SCROLL_TRACK = 0x14FFFFFF;
	public static final int SCROLL_THUMB = 0x42FFFFFF;

	// Radii. Small on purpose: a short arc cannot show a staircase.
	public static final int RADIUS_WINDOW = 12;
	public static final int RADIUS_PANEL = 10;
	public static final int RADIUS_ROW = 6;
	public static final int RADIUS_CHIP = 4;

	public static final float OPEN_SECONDS = 0.18F;
}
