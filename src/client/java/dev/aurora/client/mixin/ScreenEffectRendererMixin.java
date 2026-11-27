package dev.aurora.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.feature.FeatureIds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Screen overlays: fire, water and the pumpkin view block.
 *
 * <p>Targets the three private draw helpers instead of
 * {@code renderScreenEffect}, so the item-activation animation keeps working.
 * Fallback: without these injectors every overlay is drawn.</p>
 */
@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {
	@Inject(method = "renderWater", at = @At("HEAD"), cancellable = true, require = 0)
	private static void aurora$removeWater(Minecraft minecraft, PoseStack poseStack,
			MultiBufferSource bufferSource, CallbackInfo ci) {
		if (AuroraClient.isFeatureEnabled(FeatureIds.REMOVE_WATER)) {
			ci.cancel();
		}
	}

	@Inject(method = "renderFire", at = @At("HEAD"), cancellable = true, require = 0)
	private static void aurora$removeFire(PoseStack poseStack, MultiBufferSource bufferSource, CallbackInfo ci) {
		if (AuroraClient.isFeatureEnabled(FeatureIds.REMOVE_FIRE)) {
			ci.cancel();
		}
	}

	@Inject(method = "renderTex", at = @At("HEAD"), cancellable = true, require = 0)
	private static void aurora$removePumpkin(TextureAtlasSprite sprite, PoseStack poseStack,
			MultiBufferSource bufferSource, CallbackInfo ci) {
		if (AuroraClient.isFeatureEnabled(FeatureIds.REMOVE_PUMPKIN)) {
			ci.cancel();
		}
	}
}
