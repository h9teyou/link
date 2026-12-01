package dev.aurora.client.marker;

import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Guards the one conversion every world label depends on. */
class MarkerProjectionTest {
	private final Matrix4f identity = new Matrix4f();
	private final Vector4f scratch = new Vector4f();
	private final float[] out = new float[2];

	@Test
	void theCentreOfTheViewMapsToTheCentreOfTheScreen() {
		MarkerProjection.State state = MarkerProjection.project(identity, scratch,
			0.0D, 0.0D, -1.0D, 0.0D, 0.0D, 0.0D, 640, 360, out);

		assertEquals(MarkerProjection.State.VISIBLE, state);
		assertEquals(320.0F, out[0], 1.0E-4F);
		assertEquals(180.0F, out[1], 1.0E-4F);
	}

	@Test
	void anOffAxisPointMapsRightAndUp() {
		MarkerProjection.State state = MarkerProjection.project(identity, scratch,
			0.5D, 0.5D, -1.0D, 0.0D, 0.0D, 0.0D, 640, 360, out);

		assertEquals(MarkerProjection.State.VISIBLE, state);
		assertEquals(480.0F, out[0], 1.0E-4F);
		assertEquals(90.0F, out[1], 1.0E-4F);
	}

	@Test
	void aPointBehindTheCameraIsRejected() {
		// Only a real projection matrix puts the camera looking down -Z, so the
		// sign of w is meaningful. A point at +Z is behind it.
		Matrix4f perspective = new Matrix4f().perspective((float) Math.toRadians(70.0D), 16.0F / 9.0F, 0.05F, 512.0F);

		MarkerProjection.State state = MarkerProjection.project(perspective, scratch,
			0.0D, 0.0D, 1.0D, 0.0D, 0.0D, 0.0D, 640, 360, out);

		assertEquals(MarkerProjection.State.BEHIND, state);
	}

	@Test
	void aPointOutsideTheFrustumIsOffscreenButStillWritten() {
		MarkerProjection.State state = MarkerProjection.project(identity, scratch,
			3.0D, 0.0D, -1.0D, 0.0D, 0.0D, 0.0D, 640, 360, out);

		assertEquals(MarkerProjection.State.OFFSCREEN, state);
		assertEquals(1280.0F, out[0], 1.0E-4F);
	}

	@Test
	void thePixelScalesWithTheGuiSizeNotTheFramebuffer() {
		MarkerProjection.project(identity, scratch, 0.0D, 0.0D, -1.0D, 0.0D, 0.0D, 0.0D, 640, 360, out);
		float firstX = out[0];
		float firstY = out[1];

		MarkerProjection.project(identity, scratch, 0.0D, 0.0D, -1.0D, 0.0D, 0.0D, 0.0D, 1280, 720, out);

		assertEquals(firstX * 2.0F, out[0], 1.0E-4F);
		assertEquals(firstY * 2.0F, out[1], 1.0E-4F);
	}

	@Test
	void theCameraPositionIsSubtractedBeforeTheTransform() {
		MarkerProjection.State state = MarkerProjection.project(identity, scratch,
			100.0D, 64.0D, 100.0D, 100.0D, 64.0D, 101.0D, 640, 360, out);

		assertEquals(MarkerProjection.State.VISIBLE, state);
		assertEquals(320.0F, out[0], 1.0E-4F);
		assertEquals(180.0F, out[1], 1.0E-4F);
	}

	@Test
	void aPerspectiveProjectionKeepsTheCentreAndPushesTheSideOut() {
		Matrix4f perspective = new Matrix4f().perspective((float) Math.toRadians(70.0D), 16.0F / 9.0F, 0.05F, 512.0F);

		assertEquals(MarkerProjection.State.VISIBLE, MarkerProjection.project(perspective, scratch,
			0.0D, 0.0D, -10.0D, 0.0D, 0.0D, 0.0D, 640, 360, out));
		assertEquals(320.0F, out[0], 1.0E-3F);

		assertTrue(MarkerProjection.project(perspective, scratch,
			100.0D, 0.0D, -10.0D, 0.0D, 0.0D, 0.0D, 640, 360, out) == MarkerProjection.State.OFFSCREEN);
	}

	@Test
	void aPointBeyondTheFarPlaneIsOffscreen() {
		Matrix4f perspective = new Matrix4f().perspective((float) Math.toRadians(70.0D), 16.0F / 9.0F, 0.05F, 64.0F);

		assertEquals(MarkerProjection.State.OFFSCREEN, MarkerProjection.project(perspective, scratch,
			0.0D, 0.0D, -100.0D, 0.0D, 0.0D, 0.0D, 640, 360, out));
	}
}
