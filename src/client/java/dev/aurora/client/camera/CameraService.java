package dev.aurora.client.camera;

/**
 * The single owner of camera values Aurora changes.
 *
 * <p>Features never write FOV or bobbing directly; they only set a target or a
 * flag here. The mixin reads the computed values, which keeps the order of
 * application fixed no matter which features are on.</p>
 *
 * <p>FOV is expressed as a <em>factor</em> applied to the value vanilla already
 * computed. Nothing is saved and restored, so sprint, potion, underwater and
 * other mods' FOV changes keep composing. "Restore" simply means the factor is
 * back to {@code 1.0}.</p>
 */
public final class CameraService {
	/** Time constant of the zoom ease; 95 % of the target is reached in ~150 ms. */
	private static final float ZOOM_TAU_SECONDS = 0.05F;
	private static final float SETTLE_EPSILON = 0.001F;
	private static final float MIN_FACTOR = 0.05F;
	private static final float MIN_FOV_DEGREES = 1.0F;
	private static final float MAX_FRAME_DELTA_SECONDS = 0.1F;

	private float factor = 1.0F;
	private float target = 1.0F;
	private boolean noBob;
	private float damageTiltFactor = 1.0F;
	private long lastFrameNanos;

	/** Sets the zoom destination; {@code 1.0} means "no zoom". */
	public void setZoomTarget(float value) {
		this.target = Math.max(MIN_FACTOR, Math.min(1.0F, value));
	}

	/**
	 * Advances the zoom ease and returns the current factor.
	 *
	 * <p>Called once per rendered frame from the FOV mixin. The frame delta comes
	 * from the clock, not from the 20 Hz client tick, so the zoom feels the same
	 * at 30 and 240 fps. Allocation-free.</p>
	 */
	public float fovFactor() {
		long now = System.nanoTime();
		float delta = lastFrameNanos == 0L ? 0.016F : (now - lastFrameNanos) / 1.0E9F;
		lastFrameNanos = now;

		if (delta <= 0.0F) {
			return factor;
		}

		delta = Math.min(delta, MAX_FRAME_DELTA_SECONDS);
		float alpha = 1.0F - (float) Math.exp(-delta / ZOOM_TAU_SECONDS);
		factor += (target - factor) * alpha;

		if (Math.abs(target - factor) <= SETTLE_EPSILON) {
			factor = target;
		}

		return factor;
	}

	/** Applies the zoom factor to a vanilla FOV and keeps the result sane. */
	public float applyToFov(float vanillaFov) {
		return Math.max(MIN_FOV_DEGREES, vanillaFov * fovFactor());
	}

	public boolean noBobActive() {
		return noBob;
	}

	public void setNoBob(boolean value) {
		this.noBob = value;
	}

	/** 1.0 keeps vanilla damage tilt, 0.0 removes it. */
	public float damageTiltFactor() {
		return damageTiltFactor;
	}

	public void setDamageTiltFactor(float value) {
		this.damageTiltFactor = Math.max(0.0F, Math.min(1.0F, value));
	}

	public boolean isZooming() {
		return factor < 1.0F || target < 1.0F;
	}

	/**
	 * Drops zoom back to vanilla. Called when the feature is disabled, on world
	 * unload and on respawn. Bob is a persistent setting, so it is untouched.
	 */
	public void reset() {
		factor = 1.0F;
		target = 1.0F;
		lastFrameNanos = 0L;
	}
}
