package dev.aurora.client.hud;

import dev.aurora.client.config.AuroraConfig;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Predicate;

/**
 * The vanilla HUD elements Aurora can hide.
 *
 * <p>Each row pairs a Fabric element id with the config field that controls it.
 * The predicate is a constant per constant, so checking visibility per frame
 * allocates nothing.</p>
 */
public enum HudRow {
	HOTBAR("hotbar", VanillaHudElements.HOTBAR, settings -> settings.hotbar),
	HEALTH("health", VanillaHudElements.HEALTH_BAR, settings -> settings.health),
	HUNGER("hunger", VanillaHudElements.FOOD_BAR, settings -> settings.hunger),
	ARMOR("armor", VanillaHudElements.ARMOR_BAR, settings -> settings.armor),
	AIR("air", VanillaHudElements.AIR_BAR, settings -> settings.air),
	EXPERIENCE("experience", VanillaHudElements.INFO_BAR, settings -> settings.experience),
	MOUNT_HEALTH("mount_health", VanillaHudElements.MOUNT_HEALTH, settings -> settings.mountHealth),
	BOSS_BAR("boss_bar", VanillaHudElements.BOSS_BAR, settings -> settings.bossBar),
	HELD_ITEM_TOOLTIP("held_item_tooltip", VanillaHudElements.HELD_ITEM_TOOLTIP,
		settings -> settings.heldItemTooltip);

	private final String id;
	private final ResourceLocation element;
	private final Predicate<AuroraConfig.HudVisibility> visible;

	HudRow(String id, ResourceLocation element, Predicate<AuroraConfig.HudVisibility> visible) {
		this.id = id;
		this.element = element;
		this.visible = visible;
	}

	public String id() {
		return id;
	}

	public ResourceLocation element() {
		return element;
	}

	public boolean isVisible(AuroraConfig.HudVisibility settings) {
		return visible.test(settings);
	}
}
