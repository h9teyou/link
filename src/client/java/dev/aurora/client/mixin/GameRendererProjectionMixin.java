package dev.aurora.client.mixin;

import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureIds;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Custom aspect ratio.
 *
 * <p>Target: {@code GameRenderer#getProjectionMatrix(float)}.
 * Reason: the projection matrix is the only place the window aspect enters the
 * world render; replacing it stretches the world without touching the GUI.
 * Fallback: without this injector the vanilla window aspect is used.</p>
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererProjectionMixin {
	@Shadow
	public abstract float getDepthFar();

	@Inject(method = "getProjectionMatrix", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$aspectRatio(float fov, CallbackInfoReturnable<Matrix4f> cir) {
		if (!AuroraClient.isFeatureEnabled(FeatureIds.ASPECT_RATIO)) {
			return;
		}

		AuroraConfig config = AuroraClient.configOrNull();

		if (config == null || config.visuals.aspectRatio == AuroraConfig.AspectRatioPreset.VANILLA) {
			return;
		}

		float aspect = config.visuals.aspectRatio.resolve(config.visuals.customAspect);

		if (aspect <= 0.0F) {
			return;
		}

		cir.setReturnValue(new Matrix4f().perspective(
			fov * (float) (Math.PI / 180.0),
			aspect,
			0.05F,
			getDepthFar()
		));
	}
}
