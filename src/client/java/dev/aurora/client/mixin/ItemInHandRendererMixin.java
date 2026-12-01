package dev.aurora.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureIds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * First-person view-model offsets and swing animation.
 *
 * <p>Offsets target the {@code PoseStack#pushPose()} call inside
 * {@code ItemInHandRenderer#renderArmWithItem(...)}. Reason: the method pushes
 * and pops its own pose for exactly one hand, so injecting after that push keeps
 * the offset local to that hand and lets the vanilla pop undo it. Injecting at
 * HEAD instead would leave the transform on the shared stack, so the off-hand
 * and the scoping path would inherit it. Fallback: without this injector the
 * hand stays vanilla.</p>
 *
 * <p>Swing presets target {@code ItemInHandRenderer#swingArm(...)} at the head.
 * Reason: that method is the only place where the swing arc is built, and it is
 * reached from every item branch, so one hook covers swords, bows and empty
 * hands. The replacement is the vanilla transform with a different curve, so the
 * hand can never end up somewhere the vanilla pop does not expect. Fallback:
 * without this injector the vanilla swing plays.</p>
 *
 * <p>Hide hand targets {@code ItemInHandRenderer#renderHandsWithItems(...)} at
 * the head. Reason: that method draws both first-person hands and nothing else,
 * so cancelling it removes the view model without touching the held item in the
 * world, other players, or the HUD. Fallback: without this injector the hand
 * stays visible.</p>
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
	@Invoker("applyItemArmTransform")
	protected abstract void aurora$applyItemArmTransform(PoseStack poseStack, HumanoidArm arm, float equip);

	@Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$hideHand(float partialTick, PoseStack poseStack, MultiBufferSource.BufferSource bufferSource,
			LocalPlayer player, int light, CallbackInfo ci) {
		if (AuroraClient.isFeatureEnabled(FeatureIds.HIDE_HAND)) {
			ci.cancel();
		}
	}

	@Inject(
		method = "renderArmWithItem",
		at = @At(
			value = "INVOKE",
			target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V",
			shift = At.Shift.AFTER
		),
		require = 0
	)
	private void aurora$viewModel(AbstractClientPlayer player, float partialTick, float xRot, InteractionHand hand,
			float swing, ItemStack stack, float equip, PoseStack poseStack, MultiBufferSource bufferSource, int light,
			CallbackInfo ci) {
		if (!AuroraClient.isFeatureEnabled(FeatureIds.VIEW_MODEL)) {
			return;
		}

		AuroraConfig config = AuroraClient.configOrNull();

		if (config == null) {
			return;
		}

		boolean mainHand = hand == InteractionHand.MAIN_HAND;
		AuroraConfig.Visuals visuals = config.visuals;
		float x = mainHand ? visuals.rightHandX : visuals.leftHandX;
		float y = mainHand ? visuals.rightHandY : visuals.leftHandY;
		float z = mainHand ? visuals.rightHandZ : visuals.leftHandZ;
		float scale = mainHand ? visuals.rightScale : visuals.leftScale;

		poseStack.translate(x * 0.15F, y * 0.15F, z * 0.15F);
		poseStack.scale(scale, scale, scale);
	}

	@Inject(method = "swingArm", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$swingAnimation(float swing, float equip, PoseStack poseStack, int side, HumanoidArm arm,
			CallbackInfo ci) {
		if (!AuroraClient.isFeatureEnabled(FeatureIds.SWING_ANIMATION) || Minecraft.getInstance().player == null) {
			return;
		}

		AuroraConfig config = AuroraClient.configOrNull();

		if (config == null) {
			return;
		}

		AuroraConfig.Visuals visuals = config.visuals;
		AuroraConfig.SwingPreset preset = visuals.swingPreset;
		float amplitude = visuals.swingAmplitude;

		if (preset == AuroraConfig.SwingPreset.VANILLA && Math.abs(amplitude - 1.0F) < 0.01F) {
			return;
		}

		// The same three offsets vanilla uses, so the hand leaves and returns to
		// the same place; only the rotation curve differs.
		float arc = Mth.sin(Mth.sqrt(swing) * (float) Math.PI);
		float lift = 0.2F * Mth.sin(Mth.sqrt(swing) * (float) (Math.PI * 2.0F));
		float push = -0.2F * Mth.sin(swing * (float) Math.PI);

		poseStack.translate(side * -0.4F * arc, lift, push);
		aurora$applyItemArmTransform(poseStack, arm, equip);

		switch (preset) {
			case SMOOTH -> {
				// Half-sine envelope: the arc leaves and returns to rest, peaks
				// mid-swing, and stays under vanilla's angles so the arm glides
				// instead of whipping.
				float glide = Mth.sin(swing * (float) Math.PI);
				poseStack.mulPose(Axis.YP.rotationDegrees(side * (45.0F - 10.0F * glide * amplitude)));
				poseStack.mulPose(Axis.ZP.rotationDegrees(side * -8.0F * glide * amplitude));
				poseStack.mulPose(Axis.XP.rotationDegrees(-70.0F * glide * amplitude));
				poseStack.mulPose(Axis.YP.rotationDegrees(side * -45.0F));
			}
			case SWIPE -> {
				// Same envelope, but most of the motion is a horizontal sweep.
				float glide = Mth.sin(swing * (float) Math.PI);
				poseStack.mulPose(Axis.YP.rotationDegrees(side * (45.0F + 60.0F * glide * amplitude)));
				poseStack.mulPose(Axis.ZP.rotationDegrees(side * -12.0F * glide * amplitude));
				poseStack.mulPose(Axis.XP.rotationDegrees(-28.0F * glide * amplitude));
				poseStack.mulPose(Axis.YP.rotationDegrees(side * -45.0F));
			}
			case SPIN -> {
				// Whole turns only, so the hand is back at rest when the swing
				// ends; a fractional turn would leave it rotated by the remainder.
				float turns = Math.max(1.0F, Math.round(amplitude));
				poseStack.mulPose(Axis.XP.rotationDegrees(swing * 360.0F * turns));
				poseStack.mulPose(Axis.ZP.rotationDegrees(side * 12.0F * Mth.sin(swing * (float) Math.PI)));
			}
			default -> {
				// VANILLA with a non-default amplitude: the vanilla curve, scaled.
				float turn = Mth.sin(swing * swing * (float) Math.PI);
				poseStack.mulPose(Axis.YP.rotationDegrees(side * (45.0F + turn * -20.0F * amplitude)));
				poseStack.mulPose(Axis.ZP.rotationDegrees(side * arc * -20.0F * amplitude));
				poseStack.mulPose(Axis.XP.rotationDegrees(arc * -80.0F * amplitude));
				poseStack.mulPose(Axis.YP.rotationDegrees(side * -45.0F));
			}
		}

		ci.cancel();
	}
}
