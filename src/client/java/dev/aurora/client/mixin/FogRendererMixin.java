package dev.aurora.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureIds;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Fog tint and density.
 *
 * <p>Targets two expressions inside {@code FogRenderer#setupFog(...)}: the
 * colour returned by {@code computeFogColor} and the near-fog band computed by
 * {@code Mth.clamp}. Both feed the same fog UBO, so the result is consistent
 * for terrain, sky and clouds.
 * Fallback: without these injectors vanilla fog is unchanged.</p>
 */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
	@ModifyExpressionValue(
		method = "setupFog",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/fog/FogRenderer;computeFogColor(Lnet/minecraft/client/Camera;FLnet/minecraft/client/multiplayer/ClientLevel;IFZ)Lorg/joml/Vector4f;"
		),
		require = 0
	)
	private Vector4f aurora$fogColor(Vector4f original) {
		if (!AuroraClient.isFeatureEnabled(FeatureIds.FOG)) {
			return original;
		}

		AuroraConfig config = AuroraClient.configOrNull();

		if (config == null) {
			return original;
		}

		int color = config.visuals.fogColor;
		original.set(
			((color >> 16) & 0xFF) / 255.0F,
			((color >> 8) & 0xFF) / 255.0F,
			(color & 0xFF) / 255.0F,
			1.0F
		);
		return original;
	}

	@ModifyExpressionValue(
		method = "setupFog",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(FFF)F"),
		require = 0
	)
	private float aurora$fogDensity(float original) {
		if (!AuroraClient.isFeatureEnabled(FeatureIds.FOG)) {
			return original;
		}

		AuroraConfig config = AuroraClient.configOrNull();

		if (config == null) {
			return original;
		}

		return original * (float) config.visuals.fogDensity;
	}
}
