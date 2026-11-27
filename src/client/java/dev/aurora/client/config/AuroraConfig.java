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
	public static final int CURRENT_SCHEMA = 3;

	public int schemaVersion = CURRENT_SCHEMA;
	public Hud hud = new Hud();
	public Camera camera = new Camera();
	public HudVisibility hudVisibility = new HudVisibility();
	public Visuals visuals = new Visuals();
	public HudModules hudModules = new HudModules();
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
	}

	/** Parameters for the optional Aurora HUD modules. */
	public static final class HudModules {
		public int watermarkColor = 0xFFFFFFFF;
		public boolean watermarkShowVersion = true;
		public int effectsColor = 0xFFFFFFFF;
		public boolean effectsShowDuration = true;
		public int armorColor = 0xFFFFFFFF;
		public boolean armorShowPercentage = true;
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
