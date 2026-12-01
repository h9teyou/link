package dev.aurora.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureIds;
import dev.aurora.client.render.BlockOutlineRenderer;
import dev.aurora.client.render.BlockOverlayRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Custom targeted-block outline.
 *
 * <p>Target: {@code LevelRenderer#renderBlockOutline(...)}, at the head.
 * Reason: the method owns the whole outline — hit result, shape, colour and the
 * {@code lines()} buffer — so replacing it in one place keeps vanilla's two-pass
 * guard intact instead of drawing a second outline on top of the first.
 * Fallback: if this injector does not apply, the vanilla outline is unchanged.</p>
 *
 * <p>The same hook draws the optional translucent fill. The fill is submitted
 * in the same pass as the block, so it is drawn exactly once, and when the
 * custom outline is off the vanilla one is allowed to continue underneath.</p>
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
	@Inject(method = "renderBlockOutline", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$blockOutline(Camera camera, MultiBufferSource.BufferSource bufferSource,
			PoseStack poseStack, boolean translucent, CallbackInfo ci) {
		boolean outline = AuroraClient.isFeatureEnabled(FeatureIds.BLOCK_OUTLINE);
		boolean overlay = AuroraClient.isFeatureEnabled(FeatureIds.BLOCK_OVERLAY);

		if (!outline && !overlay) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();

		if (minecraft.level == null || !(minecraft.hitResult instanceof BlockHitResult hit)
				|| hit.getType() == HitResult.Type.MISS) {
			return;
		}

		BlockPos pos = hit.getBlockPos();
		BlockState state = minecraft.level.getBlockState(pos);

		if (state.isAir() || !minecraft.level.getWorldBorder().isWithinBounds(pos)) {
			return;
		}

		// Vanilla draws the outline in exactly one of its two passes; keep that
		// split or the outline would be submitted twice.
		if (ItemBlockRenderTypes.getChunkRenderType(state).sortOnUpload() != translucent) {
			return;
		}

		AuroraConfig config = AuroraClient.configOrNull();

		if (config == null) {
			return;
		}

		VoxelShape shape = state.getShape(minecraft.level, pos);

		if (shape.isEmpty()) {
			return;
		}

		AuroraConfig.Visuals visuals = config.visuals;
		Vec3 cameraPos = camera.getPosition();

		if (overlay) {
			int alpha = Math.round(visuals.blockOverlayOpacity * 255.0F) << 24;
			int argb = alpha | (visuals.blockOverlayColor & 0x00FFFFFF);
			VertexConsumer fill = bufferSource.getBuffer(RenderType.debugQuads());
			BlockOverlayRenderer.get().render(poseStack, fill, shape, pos, cameraPos, argb);
			bufferSource.endLastBatch();
		}

		if (outline) {
			int alpha = Math.round(visuals.blockOutlineOpacity * 255.0F) << 24;
			int argb = alpha | (visuals.blockOutlineColor & 0x00FFFFFF);
			VertexConsumer consumer = bufferSource.getBuffer(RenderType.debugQuads());

			BlockOutlineRenderer.get().render(poseStack, consumer, shape, pos, cameraPos, argb,
				visuals.blockOutlineThickness, visuals.blockOutlineSmooth);

			bufferSource.endLastBatch();
			ci.cancel();
		}
	}
}
