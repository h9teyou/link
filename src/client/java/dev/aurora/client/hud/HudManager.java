package dev.aurora.client.hud;

import dev.aurora.Aurora;
import dev.aurora.client.AuroraClient;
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
	}
}
