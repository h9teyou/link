package dev.aurora.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.feature.FeatureIds;
import dev.aurora.client.render.ItemPhysicState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * Dropped items rest flat on the ground instead of hovering upright.
 *
 * <p>Target: {@code ItemEntityRenderer#render}, the vertical offset and the
 * transform applied just before the item stack is submitted.
 * Reason: a resting item only needs its hover bob removed and a quarter turn
 * about its own X axis; touching anything else would move the item away from
 * its hitbox. Airborne items keep the vanilla tumble.
 * Fallback: both injectors are optional, so a changed vanilla render path
 * leaves dropped items exactly as vanilla draws them.</p>
 */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
	@Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
	private void aurora$captureGroundState(ItemEntity entity, ItemEntityRenderState state, float partialTick,
			CallbackInfo ci) {
		((ItemPhysicState) state).aurora$setOnGround(entity.onGround());
	}

	@ModifyArgs(
		method = "render",
		at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", ordinal = 0),
		require = 0
	)
	private void aurora$restingHeight(Args args, ItemEntityRenderState state, PoseStack poseStack,
			MultiBufferSource buffers, int light) {
		if (!aurora$isFlat(state)) {
			return;
		}

		// The vanilla value is the bob plus the model lift; keeping only the
		// lift pins the item to the block it is resting on.
		args.set(1, -((float) state.item.getModelBoundingBox().minY) + 0.0625F);
	}

	@Inject(
		method = "render",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/entity/ItemEntityRenderer;renderMultipleFromCount(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/renderer/entity/state/ItemClusterRenderState;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/phys/AABB;)V",
			shift = At.Shift.BEFORE
		),
		require = 0
	)
	private void aurora$layItemFlat(ItemEntityRenderState state, PoseStack poseStack, MultiBufferSource buffers,
			int light, CallbackInfo ci) {
		if (!aurora$isFlat(state)) {
			return;
		}

		// Undo vanilla's upright spin, then tip the model onto its face so a
		// sword or a tool lies on the block instead of standing in the air.
		poseStack.mulPose(Axis.YP.rotation(-ItemEntity.getSpin(state.ageInTicks, state.bobOffset)));
		poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
	}

	private static boolean aurora$isFlat(ItemEntityRenderState state) {
		return AuroraClient.isFeatureEnabled(FeatureIds.ITEM_PHYSIC)
			&& ((ItemPhysicState) state).aurora$isOnGround();
	}
}
