package dev.aurora.client.marker;

import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Maps a world point to a GUI-scaled pixel.
 *
 * <p>Stateless on purpose: the caller owns the combined matrix, the scratch
 * vector and the output pair, so a frame allocates nothing and a JUnit test can
 * drive the function with hand-built matrices and no Minecraft classes.</p>
 *
 * <p>The point is made camera-relative before the transform, because the pose
 * matrix handed to the world render pass already has the camera at the origin
 * (the same convention {@code JumpCircleFeature} uses).</p>
 */
public final class MarkerProjection {
	/** Why a point did not produce a usable pixel. */
	public enum State {
		/** On screen; {@code out} holds the pixel. */
		VISIBLE,
		/** Behind the camera plane; {@code out} is meaningless. */
		BEHIND,
		/** In front of the camera but outside the frustum; {@code out} is unclamped. */
		OFFSCREEN
	}

	private static final float MIN_W = 1.0E-6F;

	private MarkerProjection() {
	}

	/**
	 * Projects one world point.
	 *
	 * @param viewProjection {@code projectionMatrix * positionMatrix}, reused
	 * @param scratch        a caller-owned four-component vector
	 * @param out            a caller-owned two-element array that receives
	 *                       {@code {screenX, screenY}} in GUI pixels
	 * @return whether the pixel is on screen, off screen, or behind the camera
	 */
	public static State project(Matrix4f viewProjection, Vector4f scratch,
			double px, double py, double pz,
			double camX, double camY, double camZ,
			int guiWidth, int guiHeight, float[] out) {
		scratch.set(px - camX, py - camY, pz - camZ, 1.0F);
		viewProjection.transform(scratch);

		float w = scratch.w;

		if (w <= MIN_W) {
			return State.BEHIND;
		}

		float ndcX = scratch.x / w;
		float ndcY = scratch.y / w;
		float ndcZ = scratch.z / w;

		out[0] = (ndcX * 0.5F + 0.5F) * guiWidth;
		out[1] = (0.5F - ndcY * 0.5F) * guiHeight;

		if (ndcX < -1.0F || ndcX > 1.0F || ndcY < -1.0F || ndcY > 1.0F
				|| ndcZ < -1.0F || ndcZ > 1.0F) {
			return State.OFFSCREEN;
		}

		return State.VISIBLE;
	}
}
