package dev.aurora.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.atmosphere.AtmosphereTime;
import dev.aurora.client.atmosphere.AuroraBand;
import dev.aurora.client.atmosphere.DayCurve;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureIds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Aurora band.
 *
 * <p>Target: {@code SkyRenderer#renderSunMoonAndStars(...)}, at the head.
 * Reason: that method is the one call the sky pass makes for the Overworld, it
 * runs after the sky disc and the sunset glow and before terrain, so a band
 * submitted here sits behind the world exactly like the sun and the stars.
 * Drawing in the camera's view space (not the pose the method builds) keeps the
 * aurora fixed in the world while the stars rotate past it. Fallback: without
 * this injector the vanilla sky is unchanged and nothing else notices.</p>
 *
 * <p>The band is skipped when the feature is off, when the dimension has no sky
 * (the Nether never reaches this method, the End takes the end-sky branch), when
 * the night curve is zero, and when the camera is below the surface — an
 * underground sky is never visible and the band would only cost a draw call.</p>
 *
 * <p>With a shader pack the sky is drawn by the pack; the band may then be
 * overwritten or hidden. That is the same documented yield Aurora takes on sky
 * colour, and this mixin never touches Iris or Sodium internals.</p>
 */
@Mixin(SkyRenderer.class)
public abstract class SkyRendererMixin {
	@Inject(method = "renderSunMoonAndStars", at = @At("HEAD"), require = 0)
	private void aurora$auroraBand(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource, float sunAngle,
			int moonPhase, float brightness, float starBrightness, CallbackInfo ci) {
		if (!AuroraClient.isFeatureEnabled(FeatureIds.AURORA_BAND)) {
			return;
		}

		AuroraConfig config = AuroraClient.configOrNull();

		if (config == null) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;

		if (level == null || !level.dimensionType().hasSkyLight()) {
			return;
		}

		long dayTime = AtmosphereTime.resolve(level.getDayTime(),
			AuroraClient.isFeatureEnabled(FeatureIds.TIME_CHANGER),
			config.visuals.timePreset.resolve(config.visuals.customTime));
		float alpha = DayCurve.night(dayTime) * config.atmosphere.auroraStrength;

		if (alpha <= 0.0F) {
			return;
		}

		Vec3 position = minecraft.gameRenderer.getMainCamera().getPosition();
		int blockX = Mth.floor(position.x);
		int blockY = Mth.floor(position.y);
		int blockZ = Mth.floor(position.z);

		if (blockY + 1 < level.getHeight(Heightmap.Types.MOTION_BLOCKING, blockX, blockZ)) {
			return;
		}

		AuroraBand.get().render(config.atmosphere, alpha, level.getGameTime());
	}
}
