package dev.aurora.client.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Guards the anchor maths the HUD editor and every module share. */
class HudPlacementTest {
	private static final int SCREEN_WIDTH = 320;
	private static final int SCREEN_HEIGHT = 240;

	@Test
	void cornersResolveToTheirEdges() {
		assertEquals(2, placement(AuroraConfig.HudAnchor.TOP_LEFT, 2, 2).originX(80, SCREEN_WIDTH));
		assertEquals(2, placement(AuroraConfig.HudAnchor.TOP_LEFT, 2, 2).originY(20, SCREEN_HEIGHT));
		assertEquals(SCREEN_WIDTH - 82, placement(AuroraConfig.HudAnchor.TOP_RIGHT, 2, 2)
			.originX(80, SCREEN_WIDTH));
		assertEquals(SCREEN_HEIGHT - 22, placement(AuroraConfig.HudAnchor.BOTTOM_LEFT, 2, 2)
			.originY(20, SCREEN_HEIGHT));
	}

	@Test
	void middleAnchorsCentreTheModule() {
		AuroraConfig.HudPlacement placement = placement(AuroraConfig.HudAnchor.MIDDLE_LEFT, 2, 0);
		assertEquals(2, placement.originX(80, SCREEN_WIDTH));
		assertEquals((SCREEN_HEIGHT - 20) / 2, placement.originY(20, SCREEN_HEIGHT));
	}

	@Test
	void offsetsAreClampedIntoTheScreen() {
		AuroraConfig.HudPlacement placement = placement(AuroraConfig.HudAnchor.TOP_LEFT, 1000, 1000);
		assertEquals(SCREEN_WIDTH - 80, placement.originX(80, SCREEN_WIDTH));
		assertEquals(SCREEN_HEIGHT - 20, placement.originY(20, SCREEN_HEIGHT));
	}

	@Test
	void snapKeepsTheDropPosition() {
		AuroraConfig.HudPlacement placement = placement(AuroraConfig.HudAnchor.TOP_LEFT, 2, 2);
		placement.snapTo(200, 10, 60, 20, SCREEN_WIDTH, SCREEN_HEIGHT);

		assertEquals(AuroraConfig.HudAnchor.TOP_RIGHT, placement.anchor);
		assertEquals(200, placement.originX(60, SCREEN_WIDTH));
		assertEquals(10, placement.originY(20, SCREEN_HEIGHT));
	}

	@Test
	void snapPicksTheBottomBand() {
		AuroraConfig.HudPlacement placement = placement(AuroraConfig.HudAnchor.TOP_LEFT, 2, 2);
		placement.snapTo(10, 210, 60, 20, SCREEN_WIDTH, SCREEN_HEIGHT);

		assertEquals(AuroraConfig.HudAnchor.BOTTOM_LEFT, placement.anchor);
		assertEquals(210, placement.originY(20, SCREEN_HEIGHT));
	}

	@Test
	void snapPicksTheMiddleBand() {
		AuroraConfig.HudPlacement placement = placement(AuroraConfig.HudAnchor.TOP_LEFT, 2, 2);
		placement.snapTo(10, 110, 60, 20, SCREEN_WIDTH, SCREEN_HEIGHT);

		assertEquals(AuroraConfig.HudAnchor.MIDDLE_LEFT, placement.anchor);
		assertEquals(110, placement.originY(20, SCREEN_HEIGHT));
	}

	@Test
	void nudgeMovesInScreenDirectionForEveryAnchor() {
		AuroraConfig.HudPlacement topRight = placement(AuroraConfig.HudAnchor.TOP_RIGHT, 10, 10);
		topRight.nudge(5, 0);
		assertEquals(SCREEN_WIDTH - 60 + 5, topRight.originX(50, SCREEN_WIDTH));

		AuroraConfig.HudPlacement bottomLeft = placement(AuroraConfig.HudAnchor.BOTTOM_LEFT, 10, 10);
		bottomLeft.nudge(0, 5);
		assertEquals(SCREEN_HEIGHT - 20 + 5, bottomLeft.originY(10, SCREEN_HEIGHT));
	}

	private static AuroraConfig.HudPlacement placement(AuroraConfig.HudAnchor anchor, int x, int y) {
		return new AuroraConfig.HudPlacement(anchor, x, y);
	}
}
