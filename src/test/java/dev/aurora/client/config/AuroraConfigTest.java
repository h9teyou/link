package dev.aurora.client.config;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Guards the defaults that ship to players and the schema contract. */
class AuroraConfigTest {
	@Test
	void defaultsMatchTheCurrentSchema() {
		AuroraConfig config = new AuroraConfig();

		assertEquals(AuroraConfig.CURRENT_SCHEMA, config.schemaVersion);
		assertEquals(AuroraConfig.CrosshairStyle.CROSS, config.hud.crosshairStyle);
		assertEquals(9, AuroraConfig.CrosshairStyle.values().length);
		assertEquals(0xFFFFFFFF, config.hud.crosshairColor);
		assertTrue(config.hud.crosshairOutline);
		assertEquals(1.0D, config.camera.damageTiltMultiplier);
		assertEquals(0.9F, config.ui.menuScale, 1.0E-6F);
	}

	@Test
	void theAuroraGroupShipsOffWithVisibleDefaults() {
		AuroraConfig.Atmosphere atmosphere = new AuroraConfig().atmosphere;

		assertEquals(0.6F, atmosphere.auroraStrength, 1.0E-6F);
		assertEquals(35, atmosphere.auroraElevation);
		assertEquals(0x4FD1A5, atmosphere.auroraLowColor);
		assertEquals(0x8C6BD8, atmosphere.auroraHighColor);
	}

	@Test
	void aSchemaThreeFileGainsTheGroupWithoutLosingItsOwnValues() {
		// Schema 3 had no atmosphere group. Gson runs the field initialisers for
		// the missing object, so the group's defaults are the migration.
		AuroraConfig config = new Gson().fromJson(
			"{\"schemaVersion\":3,\"visuals\":{\"fogDensity\":0.5}}", AuroraConfig.class);

		assertEquals(0.5D, config.visuals.fogDensity, 1.0E-6D);
		assertEquals(0.6F, config.atmosphere.auroraStrength, 1.0E-6F);
		assertEquals(35, config.atmosphere.auroraElevation);
	}


	@Test
	void everyHudElementStartsVisible() {
		AuroraConfig.HudVisibility visibility = new AuroraConfig.HudVisibility();

		assertTrue(visibility.hotbar);
		assertTrue(visibility.health);
		assertTrue(visibility.hunger);
		assertTrue(visibility.armor);
		assertTrue(visibility.air);
		assertTrue(visibility.experience);
		assertTrue(visibility.mountHealth);
		assertTrue(visibility.bossBar);
		assertTrue(visibility.heldItemTooltip);
	}

	@Test
	void featureMapStartsEmptySoRegistrationSeedsDefaults() {
		AuroraConfig config = new AuroraConfig();

		assertTrue(config.features.isEmpty());
		assertFalse(config.features.containsKey("no_bob"));
	}

	@Test
	void theMarkersGroupShipsOffWithVisibleDefaults() {
		AuroraConfig.Markers markers = new AuroraConfig().markers;

		assertEquals(0x8FD8FF, markers.waypointColor);
		assertEquals(32, markers.waypointHeight);
		assertEquals(0.55F, markers.waypointOpacity, 1.0E-6F);
		assertTrue(markers.waypointLabels);
		assertEquals(0xFF7A5C, markers.tntColor);
		assertEquals(32, markers.tntDistance);
		assertTrue(markers.tntDot);
		assertTrue(markers.waypoints.isEmpty());
	}

	@Test
	void normaliseTrimsDropsDuplicatesAndRepairsIds() {
		AuroraConfig config = new AuroraConfig();
		List<AuroraConfig.Waypoint> list = new ArrayList<>();

		for (int index = 0; index < 9; index++) {
			list.add(waypoint(index, index, index, null, 0));
		}

		list.add(null);
		list.add(waypoint(0, 0, 0, "minecraft:overworld", 1));
		config.markers.waypoints = list;
		config.markers.waypointColor = 0xFF123456;
		config.markers.tntColor = 0xFF00FF00;
		config.markers.waypointHeight = 900;
		config.markers.waypointOpacity = 5.0F;
		config.markers.tntDistance = 1;

		config.normalise();

		assertEquals(0x123456, config.markers.waypointColor);
		assertEquals(0x00FF00, config.markers.tntColor);
		assertEquals(128, config.markers.waypointHeight);
		assertEquals(1.0F, config.markers.waypointOpacity, 1.0E-6F);
		assertEquals(8, config.markers.tntDistance);
		assertEquals(AuroraConfig.MAX_WAYPOINTS, config.markers.waypoints.size());
		assertEquals(AuroraConfig.DEFAULT_DIMENSION, config.markers.waypoints.get(0).dimension);

		for (int index = 0; index < config.markers.waypoints.size(); index++) {
			assertTrue(config.markers.waypoints.get(index).id > 0);
		}
	}

	@Test
	void normaliseClampsCoordinatesAndReplacesDuplicateIds() {
		AuroraConfig config = new AuroraConfig();
		AuroraConfig.Waypoint first = waypoint(0, 0, 0, "minecraft:overworld", 4);
		AuroraConfig.Waypoint second = waypoint(1, 1, 1, "minecraft:the_nether", 4);
		config.markers.waypoints = new ArrayList<>(List.of(first, second));

		config.normalise();

		assertEquals(0, config.markers.waypoints.get(0).x);
		assertEquals(1, config.markers.waypoints.get(1).x);
		assertEquals(4, first.id);
		assertEquals(5, second.id);
	}

	@Test
	void normaliseClampsOutOfRangeCoordinates() {
		AuroraConfig config = new AuroraConfig();
		config.markers.waypoints = new ArrayList<>(List.of(
			waypoint(40_000_000, -40_000_000, 0, "minecraft:overworld", 1)));

		config.normalise();

		AuroraConfig.Waypoint waypoint = config.markers.waypoints.get(0);
		assertEquals(AuroraConfig.MAX_COORDINATE, waypoint.x);
		assertEquals(-AuroraConfig.MAX_COORDINATE, waypoint.y);
	}

	@Test
	void aSchemaFourFileGainsTheMarkersGroupWithDefaults() {
		AuroraConfig config = new Gson().fromJson(
			"{\"schemaVersion\":4,\"visuals\":{\"fogDensity\":0.5}}", AuroraConfig.class);

		assertEquals(0.5D, config.visuals.fogDensity, 1.0E-6D);
		assertEquals(32, config.markers.waypointHeight);
		assertTrue(config.markers.waypoints.isEmpty());
	}

	@Test
	void aSchemaFiveFixtureRoundTripsTheWaypointList() {
		AuroraConfig config = new AuroraConfig();
		config.markers.waypoints.add(waypoint(120, 64, -330, "minecraft:the_nether", 7));

		Gson gson = new Gson();
		AuroraConfig loaded = gson.fromJson(gson.toJson(config), AuroraConfig.class);

		assertEquals(AuroraConfig.CURRENT_SCHEMA, loaded.schemaVersion);
		assertEquals(1, loaded.markers.waypoints.size());
		assertEquals("minecraft:the_nether", loaded.markers.waypoints.get(0).dimension);
		assertEquals(7, loaded.markers.waypoints.get(0).id);
		assertEquals(-330, loaded.markers.waypoints.get(0).z);
	}

	@Test
	void normaliseClampsTheMenuScale() {
		AuroraConfig config = new AuroraConfig();
		config.ui.menuScale = 5.0F;

		config.normalise();

		assertEquals(AuroraConfig.MENU_SCALE_MAX, config.ui.menuScale, 1.0E-6F);

		config.ui.menuScale = Float.NaN;
		config.normalise();

		assertEquals(AuroraConfig.MENU_SCALE_DEFAULT, config.ui.menuScale, 1.0E-6F);

		config.ui = null;
		config.normalise();

		assertNotNull(config.ui);
		assertEquals(AuroraConfig.MENU_SCALE_DEFAULT, config.ui.menuScale, 1.0E-6F);
	}

	@Test
	void aSchemaFiveFileWithoutTheUiGroupGainsTheDefaultScale() {
		AuroraConfig config = new Gson().fromJson(
			"{\"schemaVersion\":5,\"visuals\":{\"fogDensity\":0.5}}", AuroraConfig.class);

		assertNotNull(config.ui);
		assertEquals(AuroraConfig.MENU_SCALE_DEFAULT, config.ui.menuScale, 1.0E-6F);
	}

	private static AuroraConfig.Waypoint waypoint(int x, int y, int z, String dimension, int id) {
		AuroraConfig.Waypoint waypoint = new AuroraConfig.Waypoint();
		waypoint.x = x;
		waypoint.y = y;
		waypoint.z = z;
		waypoint.dimension = dimension;
		waypoint.id = id;
		return waypoint;
	}
}
