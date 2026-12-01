package dev.aurora.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.aurora.Aurora;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;

/**
 * Owns the Aurora config file.
 *
 * <p>Writes go through a temporary sibling file and an atomic move, so a crash
 * during save cannot leave a half-written config behind. Reads are validated
 * and clamped; a broken file is backed up and replaced with defaults instead of
 * preventing the game from starting.</p>
 *
 * <p>Saves are debounced because feature toggles can happen in bursts. A file
 * that changes on disk while the game is running wins over in-memory state the
 * next time the settings screen opens — see {@link #reloadIfChanged()}.</p>
 */
public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder()
		.setPrettyPrinting()
		.disableHtmlEscaping()
		.create();

	private static final String FILE_NAME = "aurora.json";
	private static final long SAVE_DEBOUNCE_MS = 500L;

	private final Path path;
	private final Path backupPath;

	private AuroraConfig config = new AuroraConfig();
	private long lastKnownModified = -1L;
	private boolean dirty;
	private long lastChangeMillis;

	public ConfigManager() {
		this.path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
		this.backupPath = path.resolveSibling(FILE_NAME + ".bak");
	}

	public Path path() {
		return path;
	}

	public AuroraConfig config() {
		return config;
	}

	public synchronized void load() {
		if (!Files.exists(path)) {
			save();
			return;
		}

		try {
			String json = Files.readString(path, StandardCharsets.UTF_8);
			JsonObject root = JsonParser.parseString(json).getAsJsonObject();
			AuroraConfig loaded = GSON.fromJson(root, AuroraConfig.class);

			if (loaded == null) {
				throw new IOException("Config root is null");
			}

			migrate(root, loaded);
			config = loaded;
			validate();
			lastKnownModified = modifiedTime();
			dirty = false;
		} catch (Exception exception) {
			Aurora.LOGGER.error("Could not read {}; using defaults", path, exception);
			backup();
			config = new AuroraConfig();
			validate();
			save();
		}
	}

	/**
	 * Re-reads the file when it changed on disk since the last load.
	 *
	 * @return {@code true} when the config was replaced and callers must re-bind
	 *         their settings objects
	 */
	public synchronized boolean reloadIfChanged() {
		long modified = modifiedTime();

		if (modified <= 0 || modified == lastKnownModified) {
			return false;
		}

		load();
		return true;
	}

	/** Marks the config dirty; {@link #tick()} writes it once the burst settles. */
	public synchronized void saveDebounced() {
		dirty = true;
		lastChangeMillis = System.currentTimeMillis();
	}

	/** Writes pending changes now. Called on screen close and on shutdown. */
	public synchronized void flush() {
		if (dirty) {
			save();
		}
	}

	/** Called once per client tick; owns the debounce timer. */
	public void tick() {
		if (!dirty) {
			return;
		}

		if (System.currentTimeMillis() - lastChangeMillis >= SAVE_DEBOUNCE_MS) {
			save();
		}
	}

	public synchronized void save() {
		try {
			Files.createDirectories(path.getParent());
			Path temporary = path.resolveSibling(FILE_NAME + ".tmp");
			Files.writeString(temporary, GSON.toJson(config), StandardCharsets.UTF_8);

			try {
				Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException ignored) {
				Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
			}

			dirty = false;
			lastKnownModified = modifiedTime();
		} catch (IOException exception) {
			Aurora.LOGGER.error("Could not write {}", path, exception);
		}
	}

	/**
	 * Replaces the whole tree with defaults and writes it. Feature defaults are
	 * re-seeded by {@code FeatureManager#resetToDefaults()}, which must run after
	 * this method.
	 */
	public synchronized void resetToDefaults() {
		config = new AuroraConfig();
		validate();
		save();
	}

	private long modifiedTime() {
		try {
			return Files.getLastModifiedTime(path).toMillis();
		} catch (IOException ignored) {
			return -1L;
		}
	}

	private void backup() {
		if (!Files.exists(path)) {
			return;
		}

		try {
			Files.copy(path, backupPath, StandardCopyOption.REPLACE_EXISTING);
			Aurora.LOGGER.warn("Kept the previous config as {}", backupPath);
		} catch (IOException exception) {
			Aurora.LOGGER.warn("Could not back up {}", path, exception);
		}
	}

	/**
	 * Schema 1 kept enable flags next to camera parameters. Those duplicates are
	 * gone in schema 2, so their values are carried over into {@code features}
	 * before validation drops the old fields.
	 */
	private void migrate(JsonObject root, AuroraConfig loaded) {
		int version = root.has("schemaVersion") ? root.get("schemaVersion").getAsInt() : 1;

		if (loaded.features == null) {
			loaded.features = new LinkedHashMap<>();
		}

		if (version < 2 && root.has("camera") && root.get("camera").isJsonObject()) {
			JsonObject camera = root.getAsJsonObject("camera");
			seedLegacyToggle(camera, "disableViewBobbing", "no_bob", loaded);
			seedLegacyToggle(camera, "zoomEnabled", "zoom", loaded);
		}

		if (version > AuroraConfig.CURRENT_SCHEMA) {
			Aurora.LOGGER.warn("Config schema {} is newer than supported schema {}; keeping known fields",
				version, AuroraConfig.CURRENT_SCHEMA);
		}

		loaded.schemaVersion = AuroraConfig.CURRENT_SCHEMA;
	}

	private static void seedLegacyToggle(JsonObject camera, String legacyField, String featureId,
			AuroraConfig loaded) {
		if (!camera.has(legacyField) || !camera.get(legacyField).isJsonPrimitive()) {
			return;
		}

		loaded.features.putIfAbsent(featureId, camera.get(legacyField).getAsBoolean());
	}

	private void validate() {
		if (config.hud == null) {
			config.hud = new AuroraConfig.Hud();
		}
		if (config.camera == null) {
			config.camera = new AuroraConfig.Camera();
		}
		if (config.hudVisibility == null) {
			config.hudVisibility = new AuroraConfig.HudVisibility();
		}
		if (config.visuals == null) {
			config.visuals = new AuroraConfig.Visuals();
		}
		if (config.atmosphere == null) {
			config.atmosphere = new AuroraConfig.Atmosphere();
		}
		if (config.hudModules == null) {
			config.hudModules = new AuroraConfig.HudModules();
		}
		if (config.hudModules.layout == null) {
			config.hudModules.layout = new AuroraConfig.HudLayout();
		}
		if (config.highlighter == null) {
			config.highlighter = new AuroraConfig.Highlighter();
		}
		if (config.hitColor == null) {
			config.hitColor = new AuroraConfig.HitColor();
		}
		if (config.ui == null) {
			config.ui = new AuroraConfig.Ui();
		}
		if (config.features == null) {
			config.features = new LinkedHashMap<>();
		}

		config.hud.crosshairScale = clamp(config.hud.crosshairScale, 0.5F, 3.0F);
		config.hud.vanillaCrosshairScale = clamp(config.hud.vanillaCrosshairScale, 0.5F, 3.0F);
		config.hud.crosshairGap = clamp(config.hud.crosshairGap, 0, 12);
		config.hud.crosshairThickness = clamp(config.hud.crosshairThickness, 1, 4);
		config.hud.crosshairLength = clamp(config.hud.crosshairLength, 1, 16);
		config.hud.hitMarkerDurationMs = clamp(config.hud.hitMarkerDurationMs, 50, 2000);
		config.camera.zoomFovMultiplier = clamp(config.camera.zoomFovMultiplier, 0.05D, 1.0D);
		config.camera.damageTiltMultiplier = clamp(config.camera.damageTiltMultiplier, 0.0D, 1.0D);

		config.visuals.customTime = clamp(config.visuals.customTime, 0, 23999);
		config.visuals.gamma = clamp(config.visuals.gamma, 1.0D, 10.0D);
		config.visuals.fogDensity = clamp(config.visuals.fogDensity, 0.0D, 2.0D);
		config.visuals.skyTintStrength = clamp(config.visuals.skyTintStrength, 0.0F, 1.0F);
		config.visuals.blockOverlayOpacity = clamp(config.visuals.blockOverlayOpacity, 0.05F, 1.0F);
		config.visuals.particleMultiplier = clamp(config.visuals.particleMultiplier, 0.0D, 1.0D);
		config.visuals.customAspect = clamp(config.visuals.customAspect, 0.5D, 3.0D);
		config.visuals.rightHandX = clamp(config.visuals.rightHandX, -1.0F, 1.0F);
		config.visuals.rightHandY = clamp(config.visuals.rightHandY, -1.0F, 1.0F);
		config.visuals.rightHandZ = clamp(config.visuals.rightHandZ, -1.0F, 1.0F);
		config.visuals.rightScale = clamp(config.visuals.rightScale, 0.1F, 2.0F);
		config.visuals.leftHandX = clamp(config.visuals.leftHandX, -1.0F, 1.0F);
		config.visuals.leftHandY = clamp(config.visuals.leftHandY, -1.0F, 1.0F);
		config.visuals.leftHandZ = clamp(config.visuals.leftHandZ, -1.0F, 1.0F);
		config.visuals.leftScale = clamp(config.visuals.leftScale, 0.1F, 2.0F);
		config.visuals.blockOutlineOpacity = clamp(config.visuals.blockOutlineOpacity, 0.05F, 1.0F);
		config.visuals.blockOutlineThickness = clamp(config.visuals.blockOutlineThickness, 1.0F, 6.0F);
		config.visuals.swingAmplitude = clamp(config.visuals.swingAmplitude, 0.5F, 2.0F);
		config.visuals.swingSpeed = clamp(config.visuals.swingSpeed, 0.5F, 2.0F);
		config.visuals.jumpCircleRadius = clamp(config.visuals.jumpCircleRadius, 0.5F, 2.0F);
		config.visuals.chinaHatSize = clamp(config.visuals.chinaHatSize, 0.6F, 1.6F);
		config.visuals.wingsSize = clamp(config.visuals.wingsSize, 0.5F, 2.0F);
		config.visuals.dawnFogStrength = clamp(config.visuals.dawnFogStrength, 0.0F, 1.0F);

		config.atmosphere.auroraStrength = clamp(config.atmosphere.auroraStrength, 0.0F, 1.0F);
		config.atmosphere.auroraElevation = clamp(config.atmosphere.auroraElevation, 5, 85);
		config.atmosphere.auroraLowColor &= 0xFFFFFF;
		config.atmosphere.auroraHighColor &= 0xFFFFFF;

		config.highlighter.opacity = clamp(config.highlighter.opacity, 0.05F, 1.0F);

		config.hitColor.color &= 0xFFFFFF;
		config.hitColor.strength = clamp(config.hitColor.strength, 0.0F, 1.0F);
		config.hudModules.targetColor &= 0xFFFFFF;

		config.ui.menuScale = Float.isFinite(config.ui.menuScale)
			? clamp(config.ui.menuScale, AuroraConfig.MENU_SCALE_MIN, AuroraConfig.MENU_SCALE_MAX)
			: AuroraConfig.MENU_SCALE_DEFAULT;

		AuroraConfig.HudLayout layout = config.hudModules.layout;
		layout.watermark = validatePlacement(layout.watermark, AuroraConfig.HudAnchor.TOP_LEFT, 2, 2);
		layout.effects = validatePlacement(layout.effects, AuroraConfig.HudAnchor.TOP_RIGHT, 2, 2);
		layout.armor = validatePlacement(layout.armor, AuroraConfig.HudAnchor.TOP_LEFT, 2, 15);
		layout.stats = validatePlacement(layout.stats, AuroraConfig.HudAnchor.BOTTOM_RIGHT, 2, 2);
		layout.keystrokes = validatePlacement(layout.keystrokes, AuroraConfig.HudAnchor.MIDDLE_LEFT, 2, 0);
		layout.target = validatePlacement(layout.target, AuroraConfig.HudAnchor.TOP_CENTER, 0, 36);

		if (config.hudModules.targetHudPlacement == null) {
			config.hudModules.targetHudPlacement = AuroraConfig.TargetHudPlacement.ABOVE_HEAD;
		}

		if (config.hud.crosshairStyle == null) {
			config.hud.crosshairStyle = AuroraConfig.CrosshairStyle.CROSS;
		}
		if (config.visuals.timePreset == null) {
			config.visuals.timePreset = AuroraConfig.TimePreset.DAY;
		}
		if (config.visuals.aspectRatio == null) {
			config.visuals.aspectRatio = AuroraConfig.AspectRatioPreset.VANILLA;
		}
		if (config.visuals.swingPreset == null) {
			config.visuals.swingPreset = AuroraConfig.SwingPreset.VANILLA;
		}
		if (config.highlighter.style == null) {
			config.highlighter.style = AuroraConfig.HighlighterStyle.GLOW;
		}

		config.normalise();
	}

	private static AuroraConfig.HudPlacement validatePlacement(AuroraConfig.HudPlacement placement,
			AuroraConfig.HudAnchor anchor, int x, int y) {
		if (placement == null) {
			return new AuroraConfig.HudPlacement(anchor, x, y);
		}

		if (placement.anchor == null) {
			placement.anchor = anchor;
		}

		placement.x = clamp(placement.x, -2000, 2000);
		placement.y = clamp(placement.y, -2000, 2000);
		return placement;
	}

	private static float clamp(float value, float minimum, float maximum) {
		return Math.max(minimum, Math.min(maximum, value));
	}

	private static int clamp(int value, int minimum, int maximum) {
		return Math.max(minimum, Math.min(maximum, value));
	}

	private static double clamp(double value, double minimum, double maximum) {
		return Math.max(minimum, Math.min(maximum, value));
	}
}
