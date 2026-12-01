package dev.aurora.client.hud;

import dev.aurora.Aurora;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureIds;
import dev.aurora.client.feature.FeatureManager;
import dev.aurora.client.marker.TntTimerFeature;
import dev.aurora.client.marker.WaypointsFeature;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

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
	/**
	 * Set while the layout editor is open: the editor draws every module itself
	 * so a drag can preview a position the config does not have yet. Without
	 * this the layer and the editor would draw each module twice.
	 */
	private static boolean suspended;

	private HudManager() {
	}

	public static void suspendModules() {
		suspended = true;
	}

	public static void resumeModules() {
		suspended = false;
	}

	public static void install(AuroraClient client) {
		CrosshairFeature crosshair = client.features().get(CrosshairFeature.ID, CrosshairFeature.class);
		HitMarkerFeature hitMarker = client.features().get(HitMarkerFeature.ID, HitMarkerFeature.class);
		HudVisibilityFeature visibility = client.features().get(HudVisibilityFeature.ID, HudVisibilityFeature.class);
		WatermarkFeature watermark = client.features().get(WatermarkFeature.ID, WatermarkFeature.class);
		EffectsHudFeature effects = client.features().get(EffectsHudFeature.ID, EffectsHudFeature.class);
		ArmorHudFeature armor = client.features().get(ArmorHudFeature.ID, ArmorHudFeature.class);
		StatsHudFeature stats = client.features().get(StatsHudFeature.ID, StatsHudFeature.class);
		KeystrokesFeature keystrokes = client.features().get(KeystrokesFeature.ID, KeystrokesFeature.class);
		TargetHudFeature targetHud = client.features().get(TargetHudFeature.ID, TargetHudFeature.class);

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
			(context, tickCounter) -> renderModule(watermark, context));

		HudElementRegistry.attachElementAfter(VanillaHudElements.STATUS_EFFECTS, Aurora.id("effects_hud"),
			(context, tickCounter) -> renderModule(effects, context));

		HudElementRegistry.attachElementAfter(VanillaHudElements.ARMOR_BAR, Aurora.id("armor_hud"),
			(context, tickCounter) -> renderModule(armor, context));

		HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT, Aurora.id("stats_hud"),
			(context, tickCounter) -> renderModule(stats, context));

		HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT, Aurora.id("keystrokes"),
			(context, tickCounter) -> renderModule(keystrokes, context));

		HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT, Aurora.id("target_hud"),
			(context, tickCounter) -> renderModule(targetHud, context));

		// World markers draw their own cached labels. The manager runs the call,
		// so a broken feature disables itself instead of taking the HUD down.
		TntTimerFeature tntTimer = client.features().get(TntTimerFeature.ID, TntTimerFeature.class);
		WaypointsFeature waypoints = client.features().get(WaypointsFeature.ID, WaypointsFeature.class);
		FeatureManager features = client.features();

		HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT, Aurora.id("world_markers"),
			(context, tickCounter) -> {
				features.runGuarded(tntTimer, tntTimer.labelTask(), context);
				features.runGuarded(waypoints, waypoints.labelTask(), context);
			});
	}

	/**
	 * Places one module from its anchor and draws it.
	 *
	 * <p>The anchor resolves to a screen position before any pixel is written,
	 * which is what lets the editor move a module without teaching every
	 * renderer about the editor.</p>
	 */
	private static void renderModule(HudModule module, GuiGraphics graphics) {
		if (suspended || !module.isEnabled()) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		Font font = minecraft.font;
		int width = module.hudWidth(font);
		int height = module.hudHeight(font);

		if (width <= 0 || height <= 0) {
			return;
		}

		AuroraConfig.HudPlacement placement = module.placement();

		if (placement == null) {
			return;
		}

		int screenWidth = minecraft.getWindow().getGuiScaledWidth();
		int screenHeight = minecraft.getWindow().getGuiScaledHeight();
		module.renderAt(graphics, font, placement.originX(width, screenWidth),
			placement.originY(height, screenHeight));
	}
}
