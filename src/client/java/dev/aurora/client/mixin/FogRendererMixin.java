package dev.aurora.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.atmosphere.AtmosphereTime;
import dev.aurora.client.atmosphere.DawnFog;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureIds;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fog tint, density and the dawn band.
 *
 * <p>Targets {@code FogRenderer#setupFog(...)} for the colour returned by
 * {@code computeFogColor} and the near-fog band computed by {@code Mth.clamp},
 * plus the return of {@code computeFogColor} itself for the sunrise/sunset
 * blend. All three feed the same fog UBO, so the result is consistent for
 * terrain, sky and clouds.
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

	/**
	 * Warm band at sunrise and sunset.
	 *
	 * <p>Runs after {@code computeFogColor} has picked the vanilla or the custom
	 * fog colour, so the two compose instead of overwriting each other. The
	 * day time follows the time-changer preset when that feature is on, so a
	 * locked clock does not show a dawn that is not in the sky. The band is
	 * skipped indoors and in dimensions without a sky, where a warm horizon
	 * would read as a bug.</p>
	 */
	@Inject(method = "computeFogColor", at = @At("RETURN"), cancellable = true, require = 0)
	private void aurora$dawnFog(Camera camera, float partialTick, ClientLevel level, int renderDistance,
			float darkenWorldAmount, boolean useSkyColor, CallbackInfoReturnable<Vector4f> info) {
		if (!AuroraClient.isFeatureEnabled(FeatureIds.DAWN_FOG)) {
			return;
		}

		AuroraConfig config = AuroraClient.configOrNull();

		if (config == null || !level.dimensionType().hasSkyLight()) {
			return;
		}

		// The sky reads the same resolved time, so a locked clock cannot show a
		// dawn in the fog and midnight above it.
		long dayTime = AtmosphereTime.resolve(level.getDayTime(),
			AuroraClient.isFeatureEnabled(FeatureIds.TIME_CHANGER),
			config.visuals.timePreset.resolve(config.visuals.customTime));

		float amount = DawnFog.strength(dayTime, config.visuals.dawnFogStrength);

		if (amount <= 0.001F) {
			return;
		}

		Vec3 position = camera.getPosition();
		int blockX = Mth.floor(position.x);
		int blockY = Mth.floor(position.y);
		int blockZ = Mth.floor(position.z);

		if (blockY + 1 < level.getHeight(Heightmap.Types.MOTION_BLOCKING, blockX, blockZ)) {
			return;
		}

		Vector4f fog = info.getReturnValue();
		int tint = config.visuals.dawnFogColor;

		fog.set(
			Mth.lerp(amount, fog.x, ((tint >> 16) & 0xFF) / 255.0F),
			Mth.lerp(amount, fog.y, ((tint >> 8) & 0xFF) / 255.0F),
			Mth.lerp(amount, fog.z, (tint & 0xFF) / 255.0F),
			fog.w
		);
		info.setReturnValue(fog);
	}
}
