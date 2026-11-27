package dev.aurora.client.ui.menu;

/**
 * Palette and metrics for the Aurora menu.
 *
 * <p>The look is deliberately quiet: a warm off-white sheet, charcoal ink and
 * no accent hue. Interaction is carried by value, not colour — a hovered row
 * turns dark graphite, an enabled row sits on soft grey. Every colour lives
 * here so the screen can be rethemed without touching layout code.</p>
 */
public final class MenuTheme {
	private MenuTheme() {
	}

	// Backdrop: a warm veil instead of a blackout, so the world stays readable.
	public static final int BACKDROP_TOP = 0x8CF3F0EA;
	public static final int BACKDROP_BOTTOM = 0x8CE7E3DC;

	// Panel.
	public static final int PANEL_TOP = 0xFFF8F6F2;
	public static final int PANEL_BOTTOM = 0xFFF3F0EA;
	public static final int PANEL_BORDER = 0xFFE4DFD6;
	public static final int HAIRLINE = 0xFFE7E2DA;

	// Ink. The menu has no hue accent: charcoal does the work of blue.
	public static final int ACCENT = 0xFF2C2A27;
	public static final int ACCENT_LIGHT = 0xFF4A4640;
	public static final int ACCENT_DIM = 0xFFDDD8CF;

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
	public static final int SELECTED = 0xFF2C2A27;
	public static final int TRACK = 0xFFDCD7CE;
	public static final int TRACK_ON = 0xFFC9C3B8;

	// Fully rounded pills: every control is at least as round as it is tall.
	public static final int RADIUS_PANEL = 22;
	public static final int RADIUS_CARD = 15;
	public static final int RADIUS_CONTROL = 12;

	public static final float OPEN_SECONDS = 0.34F;
}
