package dev.aurora.client.ui.menu;

/**
 * Palette and metrics for the Aurora menu.
 *
 * <p>The menu follows the dark Telegram Desktop language: a navy rail, a
 * darker content pane, flat cards, one bright blue accent and a large switch
 * per feature. Colour is information here — the blue means "on" or "primary",
 * the muted grey means "description" — so there is exactly one hue in the
 * window and no decorative gradients.</p>
 *
 * <p>Every colour lives here so the screen can be rethemed without touching
 * layout code. The one deliberate departure from the reference is
 * {@link #TEXT_ON_ACCENT}: dark ink on the bright blue button reads at 7:1,
 * where white would be 2.6:1.</p>
 */
public final class MenuTheme {
	private MenuTheme() {
	}

	// Window chrome. The rail is one step lighter than the content, which is
	// the whole two-pane cue; a border on top of that would be noise.
	public static final int WINDOW = 0xFF17212B;
	/** Content pane behind the cards. */
	public static final int CONTENT = 0xFF0E1621;
	/** The content colour with no alpha, for the scroll edge fade. */
	public static final int WINDOW_FADE = 0x000E1621;
	public static final int WINDOW_EDGE = 0x33FFFFFF;
	public static final int WINDOW_INNER_LIGHT = 0x0FFFFFFF;
	public static final int WINDOW_VEIL = 0x5A000000;
	public static final int RAIL_LINE = 0x14FFFFFF;
	public static final int RAIL_INDICATOR = 0xFF2AABEE;
	public static final int DIVIDER = 0x14FFFFFF;
	/** Soft drop shadow outside the window, painted as a few rounded bands. */
	public static final int SHADOW = 0x30000000;

	// Cards and rail rows.
	public static final int CARD = 0xFF17212B;
	public static final int CARD_HOVER = 0xFF1E2A36;
	public static final int CARD_OPEN = 0xFF1A2530;
	/** Inset well that holds an expanded card's settings. */
	public static final int BODY = 0xFF131D28;
	public static final int SELECTED = 0xFF2B5278;
	public static final int SELECTED_HOVER = 0xFF335F8A;
	public static final int ROW_HOVER = 0x14FFFFFF;
	public static final int ROW_ON = 0x0AFFFFFF;

	// Search field and popover.
	public static final int SEARCH = 0xFF242F3D;
	public static final int SEARCH_HOVER = 0xFF2A3644;
	public static final int PLACEHOLDER = 0xFF8A9EB3;
	public static final int PANEL = 0xFF1C2733;
	public static final int PANEL_EDGE = 0x24FFFFFF;

	// Ink.
	public static final int TEXT = 0xFFFFFFFF;
	public static final int TEXT_SOFT = 0xFFC9D5DF;
	/** Descriptions and counts. 4.96:1 on {@link #CARD}, 5.5:1 on {@link #CONTENT}. */
	public static final int MUTED = 0xFF7C90A5;
	public static final int DIM = 0xFF4E6072;
	public static final int TEXT_ON_ACCENT = 0xFF0E1621;

	// Controls. One blue, one grey track, one white knob.
	public static final int ACCENT = 0xFF2AABEE;
	public static final int ACCENT_HOVER = 0xFF54BEF5;
	public static final int ACCENT_PRESSED = 0xFF1E96D3;
	public static final int TRACK = 0xFF3A4A5A;
	public static final int TRACK_HOVER = 0xFF4A5C6E;
	public static final int TRACK_ON = 0xFF2AABEE;
	public static final int KNOB = 0xFFFFFFFF;
	public static final int KNOB_ON = 0xFFFFFFFF;
	public static final int KNOB_OFF = 0xFFFFFFFF;

	// Secondary button: a flat surface one step above the pane, never an
	// outline. The primary action has the only solid fill.
	public static final int GHOST = 0x00000000;
	public static final int GHOST_HOVER = 0x14FFFFFF;

	// Scrollbar. The thumb is the only affordance that says "there is more".
	public static final int SCROLL_TRACK = 0x12FFFFFF;
	public static final int SCROLL_THUMB = 0x3DFFFFFF;

	// Radii. Cards are rounder than rows; the switch is a pill.
	public static final int RADIUS_WINDOW = 14;
	public static final int RADIUS_PANEL = 12;
	public static final int RADIUS_CARD = 10;
	public static final int RADIUS_ROW = 7;
	public static final int RADIUS_CHIP = 6;

	// Card metrics, in GUI pixels.
	public static final int CARD_PAD_X = 14;
	public static final int CARD_PAD_Y = 10;
	public static final int CARD_GAP = 8;
	public static final int CARD_CHILD_INSET = 8;
	public static final int SWITCH_WIDTH = 40;
	public static final int SWITCH_HEIGHT = 22;
	public static final int SWITCH_KNOB = 8;
	public static final int CHEVRON_SIZE = 5;
	public static final int DESCRIPTION_GAP = 4;

	/**
	 * Window entrance, top edge to bottom edge. Long enough that the roll is
	 * visible at 30 FPS, short enough that it never feels like waiting.
	 */
	public static final float OPEN_SECONDS = 0.26F;
	public static final float CARD_SECONDS = 0.22F;
	public static final float POPOVER_SECONDS = 0.16F;
}
