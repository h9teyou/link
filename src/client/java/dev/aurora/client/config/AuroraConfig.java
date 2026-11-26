package dev.aurora.client.config;

import java.util.LinkedHashMap;
import java.util.Map;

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
	public static final int CURRENT_SCHEMA = 2;

	public int schemaVersion = CURRENT_SCHEMA;
	public Hud hud = new Hud();
	public Camera camera = new Camera();
	public HudVisibility hudVisibility = new HudVisibility();
	public Map<String, Boolean> features = new LinkedHashMap<>();

	public static final class Hud {
		public CrosshairStyle crosshairStyle = CrosshairStyle.CROSS;
		/** ARGB colour. 0xFFFFFFFF is opaque white. */
		public int crosshairColor = 0xFFFFFFFF;
		public float crosshairScale = 1.0F;
		public int crosshairGap = 2;
		public int crosshairThickness = 1;
		public int crosshairLength = 4;
		public boolean crosshairOutline = true;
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
}
