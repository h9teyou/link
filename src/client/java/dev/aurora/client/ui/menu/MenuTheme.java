package dev.aurora.client.ui.menu;

/**
 * Palette and metrics for the Aurora menu.
 *
 * <p>The look is deliberately strict: flat near-black surfaces, one blue
 * accent, hairline borders and small radii. No glows, no glass gradients and no
 * vanilla widget shapes. Every colour lives here so the screen can be rethemed
 * without touching layout code.</p>
 */
public final class MenuTheme {
	private MenuTheme() {
	}

	// Backdrop: near-black to deep navy.
	public static final int BACKDROP_TOP = 0xFF05070B;
	public static final int BACKDROP_BOTTOM = 0xFF0A1220;

	// Panel.
	public static final int PANEL_TOP = 0xFF0B0F16;
	public static final int PANEL_BOTTOM = 0xFF080B11;
	public static final int PANEL_BORDER = 0xFF1A2230;
	public static final int HAIRLINE = 0xFF141B26;

	// Accent.
	public static final int ACCENT = 0xFF2F6FEB;
	public static final int ACCENT_LIGHT = 0xFF6AA1FF;
	public static final int ACCENT_DIM = 0xFF16294A;

	// Text.
	public static final int TEXT = 0xFFE8EDF5;
	public static final int TEXT_SOFT = 0xFFB4C0D2;
	public static final int MUTED = 0xFF7D8AA0;
	public static final int DIM = 0xFF4E5A6C;

	// Surfaces.
	public static final int SURFACE = 0xFF0E131B;
	public static final int SURFACE_HOVER = 0xFF141A24;
	public static final int SELECTED = 0xFF111823;
	public static final int TRACK = 0xFF1B2330;

	public static final int RADIUS_PANEL = 4;
	public static final int RADIUS_CARD = 2;
	public static final int RADIUS_CONTROL = 2;

	public static final float OPEN_SECONDS = 0.18F;
}
