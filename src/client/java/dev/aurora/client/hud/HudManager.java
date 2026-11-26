package dev.aurora.client.hud;

import dev.aurora.client.AuroraClient;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Installs Aurora HUD layers.
 *
 * <p>The vanilla crosshair is replaced once at startup. The replacement
 * delegates back to the original element when the feature is disabled, which
 * preserves vanilla behaviour (including the hidden-HUD render condition)
 * without touching the registry at runtime.</p>
 */
public final class HudManager {
	private HudManager() {
	}

	public static void install(AuroraClient client) {
		CrosshairFeature crosshair = client.features().get(CrosshairFeature.ID, CrosshairFeature.class);

		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (context, tickCounter) -> {
			if (crosshair.isEnabled()) {
				Minecraft minecraft = Minecraft.getInstance();
				crosshair.render(context, minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight());
			} else {
				renderVanilla(original, context, tickCounter);
			}
		});
	}

	private static void renderVanilla(HudElement element, GuiGraphics context, DeltaTracker tickCounter) {
		element.render(context, tickCounter);
	}
}
