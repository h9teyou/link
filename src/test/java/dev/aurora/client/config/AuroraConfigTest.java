package dev.aurora.client.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
}
