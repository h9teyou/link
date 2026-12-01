package dev.aurora.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.aurora.client.render.ArmorTint;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Marks the hurt part of a living-entity render for the equipment tint.
 *
 * <p>Target: {@code LivingEntityRenderer#render(LivingEntityRenderState,
 * PoseStack, MultiBufferSource, int)} at the head and at every return.</p>
 *
 * <p>Reason: the render state already says whether this entity is flashing red
 * ({@code hasRedOverlay}); the equipment layers draw inside this call, so a
 * depth-counted flag started here is exactly the window in which they may be
 * tinted. Pushing at the head and popping at returns keeps the flag correct even
 * if a future mapping adds an early exit.</p>
 *
 * <p>Fallback: without this mixin the flag never becomes active and armour keeps
 * its vanilla colour; the body tint still works through the overlay texture.</p>
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	private static final String RENDER =
		"render(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;"
			+ "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

	@Inject(method = RENDER, at = @At("HEAD"), require = 0)
	private void aurora$pushArmorTint(LivingEntityRenderState state, PoseStack poseStack,
			MultiBufferSource buffer, int packedLight, CallbackInfo callback) {
		ArmorTint.push(state.hasRedOverlay);
	}

	@Inject(method = RENDER, at = @At("RETURN"), require = 0)
	private void aurora$popArmorTint(LivingEntityRenderState state, PoseStack poseStack,
			MultiBufferSource buffer, int packedLight, CallbackInfo callback) {
		ArmorTint.pop();
	}
}
