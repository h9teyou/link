package dev.aurora.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureIds;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Fullbright.
 *
 * <p>Target: the {@code options.gamma().get()} expression inside
 * {@code LightTexture#updateLightTexture(float)}.
 * Reason: raising the gamma here changes the lightmap without writing the
 * user's options file or touching the brightness slider.
 * Fallback: without this injector the vanilla gamma is used.</p>
 *
 * <p>Ordinal 1 is the gamma call; ordinal 0 is {@code darknessEffectScale}.</p>
 */
@Mixin(LightTexture.class)
public abstract class LightTextureMixin {
	@ModifyExpressionValue(
		method = "updateLightTexture",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;",
			ordinal = 1
		),
		require = 0
	)
	private Object aurora$fullbright(Object original) {
		if (!(original instanceof Double value) || !AuroraClient.isFeatureEnabled(FeatureIds.FULLBRIGHT)) {
			return original;
		}

		AuroraConfig config = AuroraClient.configOrNull();

		if (config == null) {
			return original;
		}

		return Math.max(value, config.visuals.gamma / 10.0D);
	}
}
