package dev.aurora.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureIds;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * First-person view-model offsets.
 *
 * <p>Target: the {@code PoseStack#pushPose()} call inside
 * {@code ItemInHandRenderer#renderArmWithItem(...)}.
 * Reason: the method pushes and pops its own pose for exactly one hand, so
 * injecting after that push keeps the offset local to that hand and lets the
 * vanilla pop undo it. Injecting at HEAD instead would leave the transform on
 * the shared stack, so the off-hand and the scoping path would inherit it.
 * Fallback: without this injector the hand stays vanilla.</p>
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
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
}
