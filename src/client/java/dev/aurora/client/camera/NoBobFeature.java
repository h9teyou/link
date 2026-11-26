package dev.aurora.client.camera;

import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;

/**
 * Removes view bobbing.
 *
 * <p>Only {@code bobView} is cancelled. Damage shake ({@code bobHurt}) stays, so
 * the player keeps their hit feedback — removing it would be a gameplay change,
 * not a visual one. The vanilla option is never written, because that would
 * persist in {@code options.txt} and leak after the feature is turned off.</p>
 */
public final class NoBobFeature extends Feature {
	public static final String ID = "no_bob";

	private final CameraService camera;

	public NoBobFeature(CameraService camera) {
		super(ID, FeatureCategory.CAMERA, false);
		this.camera = camera;
	}

	@Override
	protected void onEnable() {
		camera.setNoBob(true);
	}

	@Override
	protected void onDisable() {
		camera.setNoBob(false);
	}
}
