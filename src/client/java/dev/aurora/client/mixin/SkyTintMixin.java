package dev.aurora.client.mixin;

import dev.aurora.client.AuroraClient;
import dev.aurora.client.atmosphere.SkyTint;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureIds;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sky and cloud tint.
 *
 * <p>Targets the return values of {@code ClientLevel#getSkyColor(Vec3, float)}
 * and {@code ClientLevel#getCloudColor(float)}. Reason: the sky dome and the
 * cloud plane both read their colour from these two methods, so tinting them
 * changes the atmosphere without touching the render pipeline, the fog or the
 * lightmap. Fallback: without these injectors the sky and clouds keep their
 * vanilla colours.</p>
 *
 * <p>The mixin lives on {@code ClientLevel}, so it cannot leak into the
 * integrated server. With a shader pack the sky is drawn by the pack and may
 * ignore these values; the tint then simply has no effect, which is the same
 * yield Aurora takes everywhere else.</p>
 */
@Mixin(ClientLevel.class)
public abstract class SkyTintMixin {
	@Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true, require = 0)
	private void aurora$skyTint(Vec3 cameraPos, float partialTick, CallbackInfoReturnable<Integer> cir) {
		if (!AuroraClient.isFeatureEnabled(FeatureIds.SKY_TINT)) {
			return;
		}

		AuroraConfig config = AuroraClient.configOrNull();

		if (config == null) {
			return;
		}

		AuroraConfig.Visuals visuals = config.visuals;
		cir.setReturnValue(SkyTint.apply(cir.getReturnValueI(), visuals.skyTintColor, visuals.skyTintStrength));
	}

	@Inject(method = "getCloudColor", at = @At("RETURN"), cancellable = true, require = 0)
	private void aurora$cloudTint(float partialTick, CallbackInfoReturnable<Integer> cir) {
		if (!AuroraClient.isFeatureEnabled(FeatureIds.SKY_TINT)) {
			return;
		}

		AuroraConfig config = AuroraClient.configOrNull();

		if (config == null) {
			return;
		}

		AuroraConfig.Visuals visuals = config.visuals;
		cir.setReturnValue(SkyTint.apply(cir.getReturnValueI(), visuals.cloudTintColor, visuals.skyTintStrength));
	}
}
