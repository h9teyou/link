package dev.aurora.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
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
 * and clamped; a broken file falls back to defaults instead of preventing the
 * game from starting.</p>
 */
public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder()
		.setPrettyPrinting()
		.disableHtmlEscaping()
		.create();

	private final Path path;
	private AuroraConfig config = new AuroraConfig();

	public ConfigManager() {
		this.path = FabricLoader.getInstance().getConfigDir().resolve("aurora.json");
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
			AuroraConfig loaded = GSON.fromJson(json, AuroraConfig.class);

			if (loaded == null) {
				throw new IOException("Config root is null");
			}

			config = loaded;
			migrate();
			validate();
		} catch (Exception exception) {
			Aurora.LOGGER.error("Could not read {}; using defaults", path, exception);
			config = new AuroraConfig();
			validate();
			save();
		}
	}

	public synchronized void save() {
		try {
			Files.createDirectories(path.getParent());
			Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
			Files.writeString(temporary, GSON.toJson(config), StandardCharsets.UTF_8);

			try {
				Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException ignored) {
				Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException exception) {
			Aurora.LOGGER.error("Could not write {}", path, exception);
		}
	}

	private void migrate() {
		if (config.schemaVersion < 1) {
			config.schemaVersion = 1;
		}

		if (config.schemaVersion > AuroraConfig.CURRENT_SCHEMA) {
			Aurora.LOGGER.warn("Config schema {} is newer than supported schema {}; keeping known fields",
				config.schemaVersion, AuroraConfig.CURRENT_SCHEMA);
		}

		config.schemaVersion = AuroraConfig.CURRENT_SCHEMA;
	}

	private void validate() {
		if (config.hud == null) {
			config.hud = new AuroraConfig.Hud();
		}
		if (config.camera == null) {
			config.camera = new AuroraConfig.Camera();
		}
		if (config.features == null) {
			config.features = new LinkedHashMap<>();
		}

		config.hud.crosshairScale = clamp(config.hud.crosshairScale, 0.5F, 3.0F);
		config.hud.crosshairGap = clamp(config.hud.crosshairGap, 0, 12);
		config.hud.crosshairThickness = clamp(config.hud.crosshairThickness, 1, 4);
		config.hud.crosshairLength = clamp(config.hud.crosshairLength, 1, 16);
		config.camera.zoomFovMultiplier = clamp(config.camera.zoomFovMultiplier, 0.05D, 1.0D);

		if (config.hud.crosshairStyle == null) {
			config.hud.crosshairStyle = AuroraConfig.CrosshairStyle.CROSS;
		}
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
