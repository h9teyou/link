package dev.aurora.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.feature.FeatureIds;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Streamer mode: hide name tags.
 *
 * <p>Target: {@code EntityRenderer#renderNameTag(...)}.
 * Reason: player renderers call this method for the actual name plate, so
 * cancelling it hides names without hiding entities or chat.
 * Fallback: without this injector name tags stay visible.</p>
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
	@Inject(method = "renderNameTag", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$streamerMode(EntityRenderState state, Component component, PoseStack poseStack,
			MultiBufferSource bufferSource, int light, CallbackInfo ci) {
		if (AuroraClient.isFeatureEnabled(FeatureIds.STREAMER_MODE)) {
			ci.cancel();
		}
	}
}
