package dev.aurora.client.mixin;

import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureIds;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vignette and portal-overlay removal, plus vanilla crosshair size.
 *
 * <p>Vignette: target {@code Gui#renderVignette(GuiGraphics, Entity)}. The
 * vignette is a HUD overlay, not a world post effect, so it is cancelled here
 * without touching the world render path. Fallback: without this injector the
 * vanilla vignette is drawn.</p>
 *
 * <p>Portal: target {@code Gui#renderPortalOverlay(GuiGraphics, float)}. The
 * nether-portal wash is a screen overlay like the water one, so cancelling it
 * leaves the world render and the player state untouched. Fallback: without this
 * injector the vanilla portal overlay is drawn.</p>
 *
 * <p>Crosshair: target {@code Gui#renderCrosshair(GuiGraphics, DeltaTracker)}.
 * The whole reticle — sprite plus attack indicator — is drawn around the GUI
 * centre, so scaling the 2D pose around that centre changes its size without
 * touching the sprite or the screen coordinates. The pose is restored on
 * return; the custom reticle never reaches this method because the HUD
 * registry replaces the crosshair element. Fallback: without these injectors
 * the vanilla reticle keeps its size.</p>
 */
@Mixin(Gui.class)
public abstract class GuiMixin {
	@Unique
	private boolean aurora$crosshairScaled;

	@Inject(method = "renderVignette", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$removeVignette(GuiGraphics graphics, Entity entity, CallbackInfo ci) {
		if (AuroraClient.isFeatureEnabled(FeatureIds.REMOVE_VIGNETTE)) {
			ci.cancel();
		}
	}

	@Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$removePortal(GuiGraphics graphics, float alpha, CallbackInfo ci) {
		if (AuroraClient.isFeatureEnabled(FeatureIds.REMOVE_PORTAL)) {
			ci.cancel();
		}
	}

	@Inject(method = "renderCrosshair", at = @At("HEAD"), require = 0)
	private void aurora$beginCrosshairScale(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		aurora$crosshairScaled = false;

		if (AuroraClient.isFeatureEnabled(FeatureIds.CUSTOM_CROSSHAIR)) {
			return;
		}

		AuroraConfig config = AuroraClient.configOrNull();

		if (config == null) {
			return;
		}

		float scale = config.hud.vanillaCrosshairScale;

		if (Math.abs(scale - 1.0F) < 0.001F) {
			return;
		}

		Matrix3x2fStack pose = graphics.pose();
		float centreX = graphics.guiWidth() * 0.5F;
		float centreY = graphics.guiHeight() * 0.5F;
		pose.pushMatrix();
		pose.translate(centreX, centreY);
		pose.scale(scale, scale);
		pose.translate(-centreX, -centreY);
		aurora$crosshairScaled = true;
	}

	@Inject(method = "renderCrosshair", at = @At("RETURN"), require = 0)
	private void aurora$endCrosshairScale(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		if (aurora$crosshairScaled) {
			graphics.pose().popMatrix();
			aurora$crosshairScaled = false;
		}
	}
}
