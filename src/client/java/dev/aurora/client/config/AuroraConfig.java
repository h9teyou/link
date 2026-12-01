package dev.aurora.client.config;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Serialized user configuration.
 *
 * <p>The shape is intentionally flat and boring: Gson owns the file format,
 * nested classes own the feature groups, and {@link ConfigManager} owns
 * validation and migration. Adding a new feature means adding a parameter here
 * and a default entry in {@link #features}.</p>
 *
 * <p>{@link #features} is the only store for on/off state. The nested groups
 * hold parameters, never enable flags — a duplicate toggle is how a config
 * starts lying to its user.</p>
 */
public final class AuroraConfig {
	public static final int CURRENT_SCHEMA = 5;
	/** Bounds of the menu's uniform scale, shared by validation and the menu. */
	public static final float MENU_SCALE_MIN = 0.6F;
	public static final float MENU_SCALE_MAX = 1.3F;
	public static final float MENU_SCALE_DEFAULT = 0.9F;

	public int schemaVersion = CURRENT_SCHEMA;
	public Ui ui = new Ui();
	public Hud hud = new Hud();
	public Camera camera = new Camera();
	public HudVisibility hudVisibility = new HudVisibility();
	public Visuals visuals = new Visuals();
	public Atmosphere atmosphere = new Atmosphere();
	public HudModules hudModules = new HudModules();
	public Highlighter highlighter = new Highlighter();
	public HitColor hitColor = new HitColor();
	public Markers markers = new Markers();
	public Map<String, Boolean> features = new LinkedHashMap<>();

	/**
	 * The menu itself: presentation only, no feature flags.
	 *
	 * <p>{@link #menuScale} is a uniform zoom of the whole window, text and
	 * controls included, so lowering it shrinks the menu without squeezing the
	 * cards or the rail out of proportion.</p>
	 */
	public static final class Ui {
		/** 0.6–1.3; 1.0 is the size the layout was designed at. */
		public float menuScale = MENU_SCALE_DEFAULT;
	}

	public static final class Hud {
		public CrosshairStyle crosshairStyle = CrosshairStyle.CROSS;
		/** ARGB colour. 0xFFFFFFFF is opaque white. */
		public int crosshairColor = 0xFFFFFFFF;
		public float crosshairScale = 1.0F;
		public int crosshairGap = 2;
		public int crosshairThickness = 1;
		public int crosshairLength = 4;
		public boolean crosshairOutline = true;
		/**
		 * Size multiplier for the vanilla reticle. Only used while
		 * {@code custom_crosshair} is off, because the custom reticle has its own
		 * scale.
		 */
		public float vanillaCrosshairScale = 1.0F;
		public int hitMarkerColor = 0xFFFFFFFF;
		public int hitMarkerDurationMs = 300;
	}

	public static final class Camera {
		/**
		 * Zoomed FOV as a fraction of the vanilla FOV. 0.25 means the zoomed
		 * field of view is a quarter of the current one.
		 */
		public double zoomFovMultiplier = 0.25D;
		/**
		 * Multiplier applied to vanilla's damage tilt. 1.0 keeps vanilla,
		 * 0.0 removes the hurt camera shake entirely.
		 */
		public double damageTiltMultiplier = 1.0D;
	}

	/** {@code true} means the vanilla element is drawn. */
	public static final class HudVisibility {
		public boolean hotbar = true;
		public boolean health = true;
		public boolean hunger = true;
		public boolean armor = true;
		public boolean air = true;
		public boolean experience = true;
		public boolean mountHealth = true;
		public boolean bossBar = true;
		public boolean heldItemTooltip = true;
	}

	/**
	 * Parameters for the world, screen and hand rendering features. None of the
	 * fields here enables anything: the matching id lives in {@link #features}.
	 */
	public static final class Visuals {
		public TimePreset timePreset = TimePreset.DAY;
		/** 0–23999, used when {@link #timePreset} is {@link TimePreset#CUSTOM}. */
		public int customTime = 6000;
		/** 1.0–10.0; divided by ten before it reaches the lightmap. */
		public double gamma = 5.0D;
		public int fogColor = 0xFFA8C4E8;
		/** Multiplier of the vanilla fog band; 0 disables it, 2 doubles it. */
		public double fogDensity = 1.0D;
		/** RGB sky colour mixed into the vanilla sky at {@link #skyTintStrength}. */
		public int skyTintColor = 0x8FB8DE;
		/** RGB cloud colour mixed into the vanilla clouds. */
		public int cloudTintColor = 0xF2F2F2;
		/** 0.0–1.0; 0 keeps the vanilla sky, 1 replaces it. */
		public float skyTintStrength = 0.35F;
		/** 0.0–1.0; particles above the threshold are skipped. */
		public double particleMultiplier = 1.0D;
		public AspectRatioPreset aspectRatio = AspectRatioPreset.VANILLA;
		public double customAspect = 1.7777778D;
		public float rightHandX;
		public float rightHandY;
		public float rightHandZ;
		public float rightScale = 1.0F;
		public float leftHandX;
		public float leftHandY;
		public float leftHandZ;
		public float leftScale = 1.0F;

		/**
		 * Block outline colour as RGB; the alpha is {@link #blockOutlineOpacity}
		 * so the picker cannot silently make the outline opaque.
		 */
		public int blockOutlineColor = 0x000000;
		/** 0.05–1.0; multiplied into the outline colour at draw time. */
		public float blockOutlineOpacity = 0.72F;
		/** Line thickness in screen pixels at 1080p; 1–6. */
		public float blockOutlineThickness = 2.0F;
		/** Glide the outline between blocks instead of snapping. */
		public boolean blockOutlineSmooth = true;

		/** RGB fill colour for the targeted block; alpha is {@link #blockOverlayOpacity}. */
		public int blockOverlayColor = 0xEDE9E2;
		/** 0.05–1.0; multiplied into the fill colour at draw time. */
		public float blockOverlayOpacity = 0.2F;

		public SwingPreset swingPreset = SwingPreset.VANILLA;
		/** 0.5–2.0; scales the swing arc. 1.0 is vanilla. */
		public float swingAmplitude = 1.0F;
		/** 0.5–2.0; divides the swing duration. 1.0 is vanilla. */
		public float swingSpeed = 1.0F;

		/** RGB ring colour drawn at the feet when the local player jumps. */
		public int jumpCircleColor = 0xEDE9E2;
		/** 0.5–2.0; scales the ring radius. 1.0 is the tuned default. */
		public float jumpCircleRadius = 1.0F;

		/** RGB of the cosmetic conical hat; the renderer supplies the alpha. */
		public int chinaHatColor = 0xEDE9E2;
		/** 0.6–1.6; scales the hat radius and height together. */
		public float chinaHatSize = 1.0F;

		/** RGB of the cosmetic wings; the renderer supplies the alpha. */
		public int wingsColor = 0xEDE9E2;
		/** 0.5–2.0; scales the wing span and feather length together. */
		public float wingsSize = 1.0F;

		/** RGB of the warm fog band at sunrise and sunset. */
		public int dawnFogColor = 0xFFC08A;
		/** 0.0–1.0; how far the fog colour is pulled towards {@link #dawnFogColor}. */
		public float dawnFogStrength = 0.6F;
	}

	/**
	 * Night-sky parameters. The on/off toggle is the {@code aurora_band} entry in
	 * {@link #features}, not a field here.
	 */
	public static final class Atmosphere {
		/** 0.0–1.0; overall opacity of the band, independent of the night curve. */
		public float auroraStrength = 0.6F;
		/** 5–85; elevation of the band's centre above the horizon, in degrees. */
		public int auroraElevation = 35;
		/** RGB at the lower edge of the band. */
		public int auroraLowColor = 0x4FD1A5;
		/** RGB at the upper edge of the band. */
		public int auroraHighColor = 0x8C6BD8;
	}

	/**
	 * Inventory highlighting: a tint behind the item in every container slot.
	 *
	 * <p>Colours are RGB on purpose. The alpha is {@link #opacity} so the picker
	 * cannot make one category opaque while another stays translucent.</p>
	 */
	public static final class Highlighter {
		public HighlighterStyle style = HighlighterStyle.GLOW;
		/** 0.05–1.0; multiplied into every fill at draw time. */
		public float opacity = 0.5F;
		/** Bottom stop of {@link HighlighterStyle#GRADIENT}. */
		public int gradientColor = 0x1B1926;
		public int enchantedColor = 0xC9A2FF;
		public int totemColor = 0xFFD75E;
		public int potionColor = 0x7FE8C4;
		public int goldenAppleColor = 0xFFC94D;
		public int enderPearlColor = 0x4FD8C8;
		public int shulkerColor = 0xB58CFF;
		public int fireworkColor = 0xFF8A6B;
		public int elytraColor = 0xEDE9E2;
	}

	/**
	 * Damage-flash replacement: the colour and strength of the hurt overlay, and
	 * whether worn armour follows it.
	 *
	 * <p>{@link #color} is RGB. The alpha of the overlay texture is derived from
	 * {@link #strength}, so the picker cannot make one part opaque while another
	 * stays translucent.</p>
	 */
	public static final class HitColor {
		public int color = 0xE5484D;
		/** 0.0–1.0; how strongly the colour replaces the body tint. */
		public float strength = 0.75F;
		/** When true the armour layers are multiplied by the same colour. */
		public boolean tintArmor = true;
	}

	/** Parameters for the optional Aurora HUD modules. */
	public static final class HudModules {
		public int watermarkColor = 0xFFFFFFFF;
		public boolean watermarkShowVersion = true;
		public int effectsColor = 0xFFFFFFFF;
		public boolean effectsShowDuration = true;
		public int armorColor = 0xFFFFFFFF;
		public boolean armorShowPercentage = true;
		public int statsColor = 0xFFFFFFFF;
		public boolean statsShowFps = true;
		public boolean statsShowPing = true;
		public boolean statsShowCoords = true;
		public boolean statsShowDirection = true;
		public int keystrokesColor = 0xFFFFFFFF;
		public boolean keystrokesShowCps = true;
		public boolean keystrokesShowSpace = true;
		/** RGB accent of the target card. */
		public int targetColor = 0x2AABEE;
		/** On-screen card or a card pinned above the target's head. */
		public TargetHudPlacement targetHudPlacement = TargetHudPlacement.ABOVE_HEAD;
		/** Where each module sits; edited by the HUD editor screen. */
		public HudLayout layout = new HudLayout();
	}

	/**
	 * World-marker parameters: the local waypoint beam and the primed-TNT card.
	 *
	 * <p>Both features are off by default through {@link #features}; this group
	 * only holds their appearance and the stored waypoint list.</p>
	 */
	public static final class Markers {
		/** RGB beam and label colour; the beam alpha comes from {@link #waypointOpacity}. */
		public int waypointColor = 0x8FD8FF;
		/** Beam height in blocks above the block base; 8–128. */
		public int waypointHeight = 32;
		/** 0.1–1.0; multiplied into the beam's base alpha at draw time. */
		public float waypointOpacity = 0.55F;
		/** When false the distance label is not built, projected or drawn. */
		public boolean waypointLabels = true;
		/** RGB of the TNT card above one second. */
		public int tntColor = 0xFF7A5C;
		/** Spherical radius in blocks; 8–64. Also the query box half-extent. */
		public int tntDistance = 32;
		/** When false the card draws the text alone, without the 5×5 dot. */
		public boolean tntDot = true;
		/** Stored waypoints, capped at {@link #MAX_WAYPOINTS}. */
		public List<Waypoint> waypoints = new ArrayList<>();
	}

	/**
	 * One stored waypoint.
	 *
	 * <p>A mutable class rather than a record because Gson owns construction and
	 * every other config group uses the same shape. {@link #id} is monotonic and
	 * never reused, so the feature can key caches on it without caring about the
	 * list position.</p>
	 */
	public static final class Waypoint {
		public int x;
		public int y;
		public int z;
		/** Namespaced dimension id, compared to {@code level.dimension().location()}. */
		public String dimension = DEFAULT_DIMENSION;
		public int id;

		public Waypoint() {
		}
	}

	/** Maximum number of stored waypoints; the oldest entries are trimmed by validation. */
	public static final int MAX_WAYPOINTS = 8;
	/** Dimension a waypoint falls back to when the stored string is missing or blank. */
	public static final String DEFAULT_DIMENSION = "minecraft:overworld";
	/** Coordinate clamp; the vanilla world border is well inside this. */
	public static final int MAX_COORDINATE = 30_000_000;

	/**
	 * Repairs the whole tree in place: null groups become defaults and every
	 * numeric or colour field is clamped.
	 *
	 * <p>Pure on purpose — no I/O and no static state — so JUnit can feed it a
	 * hand-built config without touching {@code FabricLoader}. {@link
	 * ConfigManager} calls it once after load and after a reset.</p>
	 *
	 * @return {@code this}, for chaining
	 */
	public AuroraConfig normalise() {
		if (markers == null) {
			markers = new Markers();
		}
		if (markers.waypoints == null) {
			markers.waypoints = new ArrayList<>();
		}

		markers.waypointColor &= 0xFFFFFF;
		markers.tntColor &= 0xFFFFFF;
		markers.waypointHeight = clampInt(markers.waypointHeight, 8, 128);
		markers.waypointOpacity = Math.max(0.1F, Math.min(1.0F, markers.waypointOpacity));
		markers.tntDistance = clampInt(markers.tntDistance, 8, 64);

		if (hitColor == null) {
			hitColor = new HitColor();
		}

		hitColor.color &= 0xFFFFFF;
		hitColor.strength = Math.max(0.0F, Math.min(1.0F, hitColor.strength));

		Set<String> seen = new HashSet<>();
		List<Waypoint> repaired = new ArrayList<>(Math.min(markers.waypoints.size(), MAX_WAYPOINTS));

		for (Waypoint waypoint : markers.waypoints) {
			if (waypoint == null) {
				continue;
			}

			waypoint.x = clampInt(waypoint.x, -MAX_COORDINATE, MAX_COORDINATE);
			waypoint.y = clampInt(waypoint.y, -MAX_COORDINATE, MAX_COORDINATE);
			waypoint.z = clampInt(waypoint.z, -MAX_COORDINATE, MAX_COORDINATE);

			if (waypoint.dimension == null || waypoint.dimension.isBlank()) {
				waypoint.dimension = DEFAULT_DIMENSION;
			}

			if (!seen.add(waypoint.x + ":" + waypoint.y + ":" + waypoint.z + "@" + waypoint.dimension)) {
				continue;
			}

			repaired.add(waypoint);

			if (repaired.size() >= MAX_WAYPOINTS) {
				break;
			}
		}

		Set<Integer> ids = new HashSet<>();
		int highest = 0;

		for (Waypoint waypoint : repaired) {
			highest = Math.max(highest, waypoint.id);
		}

		for (Waypoint waypoint : repaired) {
			if (waypoint.id <= 0 || !ids.add(waypoint.id)) {
				waypoint.id = ++highest;
				ids.add(waypoint.id);
			}
		}

		markers.waypoints = repaired;

		if (ui == null) {
			ui = new Ui();
		}

		// A hand-edited or corrupt scale must not collapse the menu to nothing
		// or blow it past the screen edge.
		ui.menuScale = Float.isFinite(ui.menuScale)
			? Math.max(MENU_SCALE_MIN, Math.min(MENU_SCALE_MAX, ui.menuScale))
			: MENU_SCALE_DEFAULT;
		return this;
	}

	/**
	 * Screen edge a HUD module is measured from.
	 *
	 * <p>The offset is the gap between that edge and the module, so a
	 * right-anchored readout stays on the right when the window or GUI scale
	 * changes. Middle anchors keep the module vertically centred, which is what
	 * the keystrokes block wants by default.</p>
	 */
	public enum HudAnchor {
		TOP_LEFT,
		TOP_CENTER,
		TOP_RIGHT,
		MIDDLE_LEFT,
		MIDDLE_RIGHT,
		BOTTOM_LEFT,
		BOTTOM_RIGHT;

		public boolean right() {
			return this == TOP_RIGHT || this == MIDDLE_RIGHT || this == BOTTOM_RIGHT;
		}

		public boolean bottom() {
			return this == BOTTOM_LEFT || this == BOTTOM_RIGHT;
		}

		public boolean middle() {
			return this == MIDDLE_LEFT || this == MIDDLE_RIGHT;
		}
	}

	/**
	 * Serialized position of one HUD module.
	 *
	 * <p>{@link #x} and {@link #y} are offsets from the anchor edges, in GUI
	 * pixels. Origins are clamped into the screen, so a stale offset from a
	 * larger window can never push a module out of reach.</p>
	 */
	public static final class HudPlacement {
		public HudAnchor anchor = HudAnchor.TOP_LEFT;
		public int x = 2;
		public int y = 2;

		public HudPlacement() {
		}

		public HudPlacement(HudAnchor anchor, int x, int y) {
			this.anchor = anchor;
			this.x = x;
			this.y = y;
		}

		public int originX(int moduleWidth, int screenWidth) {
			int origin;

			if (anchor == HudAnchor.TOP_CENTER) {
				origin = (screenWidth - moduleWidth) / 2 + x;
			} else {
				origin = anchor != null && anchor.right() ? screenWidth - x - moduleWidth : x;
			}

			return clampInt(origin, 0, Math.max(0, screenWidth - moduleWidth));
		}

		public int originY(int moduleHeight, int screenHeight) {
			int origin;

			if (anchor != null && anchor.bottom()) {
				origin = screenHeight - y - moduleHeight;
			} else if (anchor != null && anchor.middle()) {
				origin = (screenHeight - moduleHeight) / 2 + y;
			} else {
				origin = y;
			}

			return clampInt(origin, 0, Math.max(0, screenHeight - moduleHeight));
		}

		/**
		 * Re-anchors to the nearest edge after a drag. The stored offset is
		 * recomputed from the drop position, so the module does not jump when
		 * the pointer is released.
		 */
		public void snapTo(int originX, int originY, int moduleWidth, int moduleHeight,
				int screenWidth, int screenHeight) {
			boolean right = originX + moduleWidth / 2 >= screenWidth / 2;
			int band = Math.max(1, screenHeight / 3);
			int centerY = originY + moduleHeight / 2;

			if (centerY < band) {
				anchor = right ? HudAnchor.TOP_RIGHT : HudAnchor.TOP_LEFT;
			} else if (centerY > screenHeight - band) {
				anchor = right ? HudAnchor.BOTTOM_RIGHT : HudAnchor.BOTTOM_LEFT;
			} else {
				anchor = right ? HudAnchor.MIDDLE_RIGHT : HudAnchor.MIDDLE_LEFT;
			}

			x = right ? screenWidth - originX - moduleWidth : originX;
			y = switch (anchor) {
				case BOTTOM_LEFT, BOTTOM_RIGHT -> screenHeight - originY - moduleHeight;
				case MIDDLE_LEFT, MIDDLE_RIGHT -> originY - (screenHeight - moduleHeight) / 2;
				default -> originY;
			};
			x = clampInt(x, -2000, 2000);
			y = clampInt(y, -2000, 2000);
		}

		/** Moves the module by screen pixels while keeping its anchor. */
		public void nudge(int dx, int dy) {
			boolean right = anchor != null && anchor.right();
			boolean bottom = anchor != null && anchor.bottom();
			x = clampInt(x + (right ? -dx : dx), -2000, 2000);
			y = clampInt(y + (bottom ? -dy : dy), -2000, 2000);
		}
	}

	/** Default placement of every movable Aurora HUD module. */
	public static final class HudLayout {
		public HudPlacement watermark = new HudPlacement(HudAnchor.TOP_LEFT, 2, 2);
		public HudPlacement effects = new HudPlacement(HudAnchor.TOP_RIGHT, 2, 2);
		public HudPlacement armor = new HudPlacement(HudAnchor.TOP_LEFT, 2, 15);
		public HudPlacement stats = new HudPlacement(HudAnchor.BOTTOM_RIGHT, 2, 2);
		public HudPlacement keystrokes = new HudPlacement(HudAnchor.MIDDLE_LEFT, 2, 0);
		public HudPlacement target = new HudPlacement(HudAnchor.TOP_CENTER, 0, 36);
	}

	static int clampInt(int value, int minimum, int maximum) {
		return Math.max(minimum, Math.min(maximum, value));
	}

	public enum CrosshairStyle {
		CROSS,
		CROSS_DOT,
		DOT,
		CIRCLE,
		SQUARE,
		DIAMOND,
		TRIANGLE,
		ARROW,
		STAR
	}

	public enum TimePreset {
		DAWN(23000),
		MORNING(1000),
		DAY(6000),
		EVENING(12000),
		SUNSET(13000),
		NIGHT(18000),
		CUSTOM(-1);

		private final int time;

		TimePreset(int time) {
			this.time = time;
		}

		public int resolve(int customTime) {
			return this == CUSTOM ? customTime : time;
		}
	}

	/** View-model swing animation presets. {@link #VANILLA} keeps the game's own. */
	public enum SwingPreset {
		VANILLA,
		SMOOTH,
		SWIPE,
		SPIN
	}

	/** Where the target card is drawn. */
	public enum TargetHudPlacement {
		/** Follows the HUD layout, anchored to a screen edge. */
		SCREEN,
		/** Pinned above the target's head and ignored by the HUD editor. */
		ABOVE_HEAD
	}

	/** How the inventory tint is painted inside a 16×16 slot. */
	public enum HighlighterStyle {
		/** One flat fill. */
		FILL,
		/** A soft interior with a brighter one-pixel rim, so the slot reads as lit. */
		GLOW,
		/** A vertical two-stop gradient from the category colour to the shade colour. */
		GRADIENT
	}

	public enum AspectRatioPreset {
		VANILLA(0.0F),
		RATIO_16_9(16.0F / 9.0F),
		RATIO_16_10(16.0F / 10.0F),
		RATIO_21_9(21.0F / 9.0F),
		RATIO_4_3(4.0F / 3.0F),
		CUSTOM(-1.0F);

		private final float aspect;

		AspectRatioPreset(float aspect) {
			this.aspect = aspect;
		}

		public float resolve(double customAspect) {
			return this == CUSTOM ? (float) customAspect : aspect;
		}
	}
}
