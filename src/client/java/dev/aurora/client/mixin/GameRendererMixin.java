package dev.aurora.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.camera.CameraService;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Camera hooks for zoom and view bobbing.
 *
 * <p>Both injectors are {@code require = 0} and the mixin config is not
 * required, so a future mapping change degrades to the vanilla camera instead of
 * aborting startup. Targets are pinned to 1.21.8 and verified in
 * {@code docs/designs/0002-camera-spike.md}.</p>
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	/**
	 * Target: {@code GameRenderer#getFov(Camera, float, boolean)}.
	 * Reason: zoom is a multiplier on the FOV vanilla already computed, so sprint,
	 * potion and underwater modifiers keep composing.
	 * Fallback: without this injector the FOV stays vanilla; the zoom feature
	 * simply does nothing.
	 */
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true, require = 0)
	private void aurora$applyZoom(Camera camera, float partialTick, boolean useFovSetting,
			CallbackInfoReturnable<Float> callback) {
		CameraService service = AuroraClient.cameraServiceOrNull();

		if (service == null) {
			return;
		}

		callback.setReturnValue(service.applyToFov(callback.getReturnValueF()));
	}

	/**
	 * Target: {@code GameRenderer#bobView(PoseStack, float)}.
	 * Reason: view bobbing off, damage shake kept ({@code bobHurt} is untouched).
	 * Fallback: without this injector bobbing stays on and the feature is inert.
	 */
	@Inject(method = "bobView", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$noBob(PoseStack poseStack, float partialTick, CallbackInfo callback) {
		CameraService service = AuroraClient.cameraServiceOrNull();

		if (service != null && service.noBobActive()) {
			callback.cancel();
		}
	}

	/**
	 * Target: the damage-tilt strength read inside {@code bobHurt}.
	 * Reason: scaling the value vanilla already read keeps the player's own
	 * setting intact and avoids writing {@code options.txt}.
	 * Fallback: without this injector the damage tilt stays vanilla.
	 */
	@ModifyExpressionValue(method = "bobHurt",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"),
		require = 0)
	private Object aurora$scaleDamageTilt(Object original) {
		CameraService service = AuroraClient.cameraServiceOrNull();

		if (service == null || !(original instanceof Double value)) {
			return original;
		}

		float factor = service.damageTiltFactor();
		return factor >= 1.0F ? original : value * factor;
	}
}
