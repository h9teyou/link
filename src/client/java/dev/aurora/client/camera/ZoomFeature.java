package dev.aurora.client.camera;

import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Hold-to-zoom.
 *
 * <p>Fair play: only the field of view changes. The player's reach, aim
 * assist, hitbox and sensitivity are untouched, which keeps the mod within the
 * "zoom is a fair-play FOV change" rule in {@code AGENTS.md}.</p>
 *
 * <p>The keybind is deliberately unbound by default: {@code C} belongs to
 * OptiFine and Zoomify, and {@code Z} to several zoom mods.</p>
 */
public final class ZoomFeature extends Feature {
	public static final String ID = "zoom";

	private final CameraService camera;

	private AuroraConfig.Camera settings;
	private KeyMapping key;

	public ZoomFeature(CameraService camera) {
		super(ID, FeatureCategory.CAMERA, true);
		this.camera = camera;
	}

	public void setKey(KeyMapping key) {
		this.key = key;
	}

	@Override
	public void applyConfig(AuroraConfig config) {
		this.settings = config.camera;
	}

	@Override
	public void tick(Minecraft client) {
		boolean held = key != null
			&& key.isDown()
			&& client.screen == null
			&& client.level != null
			&& client.player != null;

		camera.setZoomTarget(held ? (float) settings.zoomFovMultiplier : 1.0F);
	}

	@Override
	protected void onDisable() {
		camera.setZoomTarget(1.0F);
	}
}
