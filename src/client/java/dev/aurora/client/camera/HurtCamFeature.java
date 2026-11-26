package dev.aurora.client.camera;

import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;

/**
 * Scales vanilla's damage tilt, the camera kick when the player is hurt.
 *
 * <p>This is the same idea as BetterHurtCam, implemented without touching the
 * vanilla option: the mixin multiplies the value {@code bobHurt} already reads,
 * so the player's own damage-tilt setting still applies and nothing leaks into
 * {@code options.txt} when the feature is turned off.</p>
 */
public final class HurtCamFeature extends Feature {
	public static final String ID = "hurt_cam";

	private final CameraService camera;
	private AuroraConfig.Camera settings;

	public HurtCamFeature(CameraService camera) {
		super(ID, FeatureCategory.CAMERA, false);
		this.camera = camera;
	}

	@Override
	public void applyConfig(AuroraConfig config) {
		this.settings = config.camera;
		camera.setDamageTiltFactor(isEnabled() ? (float) settings.damageTiltMultiplier : 1.0F);
	}

	@Override
	protected void onEnable() {
		if (settings != null) {
			camera.setDamageTiltFactor((float) settings.damageTiltMultiplier);
		}
	}

	@Override
	protected void onDisable() {
		camera.setDamageTiltFactor(1.0F);
	}
}
