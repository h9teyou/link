package dev.aurora.client.config;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Serialized user configuration.
 *
 * <p>The shape is intentionally flat and boring: Gson owns the file format,
 * nested records own the feature groups, and {@link ConfigManager} owns
 * validation and migration. Adding a new feature means adding a field here and
 * a default entry in {@link #features}.</p>
 */
public final class AuroraConfig {
	public static final int CURRENT_SCHEMA = 1;

	public int schemaVersion = CURRENT_SCHEMA;
	public Hud hud = new Hud();
	public Camera camera = new Camera();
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
	}

	public static final class Camera {
		public boolean smoothCamera = false;
		public boolean disableViewBobbing = false;
		public boolean zoomEnabled = true;
		public double zoomFovMultiplier = 0.25D;
	}

	public enum CrosshairStyle {
		CROSS,
		CROSS_DOT,
		DOT
	}
}
