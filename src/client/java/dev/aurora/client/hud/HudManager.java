package dev.aurora.client.hud;

import dev.aurora.Aurora;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.feature.FeatureIds;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;

/**
 * Installs Aurora HUD layers.
 *
 * <p>Everything is installed once at startup; features gate their own drawing.
 * That is deliberate: the Fabric registry preserves the vanilla render condition
 * of each element (hidden HUD, spectator, third person), and re-registering at
 * runtime would throw that away.</p>
 *
 * <p>All lambdas here run once, at install time. Per-frame code allocates
 * nothing.</p>
 */
public final class HudManager {
	private HudManager() {
	}

	public static void install(AuroraClient client) {
		CrosshairFeature crosshair = client.features().get(CrosshairFeature.ID, CrosshairFeature.class);
		HitMarkerFeature hitMarker = client.features().get(HitMarkerFeature.ID, HitMarkerFeature.class);
		HudVisibilityFeature visibility = client.features().get(HudVisibilityFeature.ID, HudVisibilityFeature.class);
		WatermarkFeature watermark = client.features().get(WatermarkFeature.ID, WatermarkFeature.class);
		EffectsHudFeature effects = client.features().get(EffectsHudFeature.ID, EffectsHudFeature.class);
		ArmorHudFeature armor = client.features().get(ArmorHudFeature.ID, ArmorHudFeature.class);

		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (context, tickCounter) -> {
			if (crosshair.isEnabled()) {
				Minecraft minecraft = Minecraft.getInstance();
				crosshair.render(context,
					minecraft.getWindow().getGuiScaledWidth(),
					minecraft.getWindow().getGuiScaledHeight());
			} else {
				original.render(context, tickCounter);
			}
		});

		HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, Aurora.id("hit_marker"),
			(context, tickCounter) -> {
				if (hitMarker.isEnabled()) {
					Minecraft minecraft = Minecraft.getInstance();
					hitMarker.render(context,
						minecraft.getWindow().getGuiScaledWidth(),
						minecraft.getWindow().getGuiScaledHeight());
				}
			});

		for (HudRow row : HudRow.values()) {
			HudElementRegistry.replaceElement(row.element(), original -> (context, tickCounter) -> {
				if (visibility.isVisible(row)) {
					original.render(context, tickCounter);
				}
			});
		}

		// The scoreboard is a full HUD element of its own, so it can be hidden
		// through the same registry instead of a Gui mixin.
		HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, original -> (context, tickCounter) -> {
			if (!client.features().isEnabled(FeatureIds.REMOVE_SCOREBOARD)) {
				original.render(context, tickCounter);
			}
		});

		HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT, Aurora.id("watermark"),
			(context, tickCounter) -> {
				if (watermark.isEnabled()) {
					watermark.render(context);
				}
			});

		HudElementRegistry.attachElementAfter(VanillaHudElements.STATUS_EFFECTS, Aurora.id("effects_hud"),
			(context, tickCounter) -> {
				if (effects.isEnabled()) {
					effects.render(context, Minecraft.getInstance().getWindow().getGuiScaledWidth());
				}
			});

		HudElementRegistry.attachElementAfter(VanillaHudElements.ARMOR_BAR, Aurora.id("armor_hud"),
			(context, tickCounter) -> {
				if (armor.isEnabled()) {
					armor.render(context);
				}
			});
	}
}
