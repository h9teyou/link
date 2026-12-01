package dev.aurora.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * A small conical hat above the local player's head, visible in third person.
 *
 * <p>This is the one cosmetic that never touches the player model: the hat is a
 * short cone plus a shallow brim, submitted in the entity pass through the
 * existing debug-quads pipeline. Because the geometry is built around the eye
 * and rotated by the head's pitch, it follows the head instead of floating
 * level, and the cone is shaded against a fixed world-space light so it does
 * not look pasted on.</p>
 *
 * <p>Nothing here is sent to the server and nothing is drawn in first person,
 * spectator mode or while invisible. The angle table is static and a frame
 * writes a few dozen quads, so the effect allocates nothing.</p>
 */
public final class ChinaHatFeature extends Feature {
	public static final String ID = "china_hat";

	private static final int SEGMENTS = 24;
	private static final float BASE_RADIUS = 0.30F;
	private static final float HEIGHT = 0.42F;
	private static final float BRIM_RATIO = 1.45F;
	private static final float HEAD_GAP = 0.03F;
	private static final int CONE_ALPHA = 255;
	private static final int BRIM_ALPHA = 235;
	private static final double CULL_DISTANCE_SQR = 64.0D * 64.0D;
	private static final float DEG_TO_RAD = (float) (Math.PI / 180.0D);
	private static final float LIGHT_X = 0.55F;
	private static final float LIGHT_Z = -0.55F;

	private static final float[] COS = new float[SEGMENTS];
	private static final float[] SIN = new float[SEGMENTS];

	static {
		for (int index = 0; index < SEGMENTS; index++) {
			double angle = Math.PI * 2.0D * index / SEGMENTS;
			COS[index] = (float) Math.cos(angle);
			SIN[index] = (float) Math.sin(angle);
		}
	}

	/** Reused every frame; {@code rotationYXZ} mutates it in place. */
	private final Quaternionf headRotation = new Quaternionf();

	public ChinaHatFeature() {
		super(ID, FeatureCategory.WORLD, false);
	}

	/** Subscribes to the world render pass. Called once from the composition root. */
	public void install() {
		WorldRenderEvents.AFTER_ENTITIES.register(this::render);
	}

	private void render(WorldRenderContext context) {
		if (!isEnabled()) {
			return;
		}

		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client.player;

		if (player == null || client.level == null || client.options.getCameraType().isFirstPerson()) {
			return;
		}

		if (player.isSpectator() || player.isInvisible() || player.isSleeping()) {
			return;
		}

		AuroraConfig config = AuroraClient.configOrNull();
		MultiBufferSource consumers = context.consumers();
		PoseStack matrices = context.matrixStack();

		if (config == null || consumers == null || matrices == null) {
			return;
		}

		Vec3 camera = context.camera().getPosition();
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(false);
		double feetY = Mth.lerp(partialTick, player.yOld, player.getY());
		double eyeX = Mth.lerp(partialTick, player.xOld, player.getX());
		double eyeY = feetY + player.getEyeHeight();
		double eyeZ = Mth.lerp(partialTick, player.zOld, player.getZ());
		double offsetX = eyeX - camera.x;
		double offsetY = eyeY - camera.y;
		double offsetZ = eyeZ - camera.z;

		if (offsetX * offsetX + offsetY * offsetY + offsetZ * offsetZ > CULL_DISTANCE_SQR) {
			return;
		}

		float yaw = player.getYRot() * DEG_TO_RAD;
		float pitch = player.getXRot() * DEG_TO_RAD;
		float cosYaw = (float) Math.cos(yaw);
		float sinYaw = (float) Math.sin(yaw);
		float size = config.visuals.chinaHatSize;
		float baseY = (float) (feetY + player.getBbHeight() + HEAD_GAP - eyeY);
		float radius = BASE_RADIUS * size;
		float height = HEIGHT * size;
		int rgb = config.visuals.chinaHatColor & 0xFFFFFF;

		matrices.pushPose();
		matrices.translate((float) offsetX, (float) offsetY, (float) offsetZ);
		headRotation.rotationYXZ(-yaw, pitch, 0.0F);
		matrices.mulPose(headRotation);
		PoseStack.Pose pose = matrices.last();
		VertexConsumer consumer = consumers.getBuffer(RenderType.debugQuads());

		drawCone(consumer, pose, radius, height, baseY, cosYaw, sinYaw, rgb);
		drawBrim(consumer, pose, radius, baseY, cosYaw, sinYaw, rgb);
		matrices.popPose();
	}

	/** Cone sides as degenerate quads: the apex edge collapses to one point. */
	private static void drawCone(VertexConsumer consumer, PoseStack.Pose pose, float radius, float height,
			float baseY, float cosYaw, float sinYaw, int rgb) {
		int apex = shade(rgb, 1.0F, 0.35F, CONE_ALPHA);
		float apexY = baseY + height;

		for (int index = 0; index < SEGMENTS; index++) {
			int next = (index + 1) % SEGMENTS;
			int base = shade(rgb, brightness(index, cosYaw, sinYaw), 0.0F, CONE_ALPHA);
			int baseNext = shade(rgb, brightness(next, cosYaw, sinYaw), 0.0F, CONE_ALPHA);

			vertex(consumer, pose, 0.0F, apexY, 0.0F, apex);
			vertex(consumer, pose, COS[index] * radius, baseY, SIN[index] * radius, base);
			vertex(consumer, pose, COS[next] * radius, baseY, SIN[next] * radius, baseNext);
			vertex(consumer, pose, 0.0F, apexY, 0.0F, apex);
		}
	}

	/** Shallow cone from the hat base outwards; the rim dips so the top is visible. */
	private static void drawBrim(VertexConsumer consumer, PoseStack.Pose pose, float radius, float baseY,
			float cosYaw, float sinYaw, int rgb) {
		float inner = radius * 0.92F;
		float outer = radius * BRIM_RATIO;
		float outerY = baseY - radius * 0.12F;

		for (int index = 0; index < SEGMENTS; index++) {
			int next = (index + 1) % SEGMENTS;
			int shade = shade(rgb, brightness(index, cosYaw, sinYaw), -0.15F, BRIM_ALPHA);

			vertex(consumer, pose, COS[index] * inner, baseY, SIN[index] * inner, shade);
			vertex(consumer, pose, COS[index] * outer, outerY, SIN[index] * outer, shade);
			vertex(consumer, pose, COS[next] * outer, outerY, SIN[next] * outer, shade);
			vertex(consumer, pose, COS[next] * inner, baseY, SIN[next] * inner, shade);
		}
	}

	/**
	 * Dot of the outward side normal with a fixed world-space light. The cone is
	 * rotated by the head yaw, so the local angle is corrected back to world
	 * space with the cosine-sum identity; otherwise the shading would stick to
	 * the head.
	 */
	private static float brightness(int segment, float cosYaw, float sinYaw) {
		float worldCos = COS[segment] * cosYaw + SIN[segment] * sinYaw;
		float worldSin = SIN[segment] * cosYaw - COS[segment] * sinYaw;
		return 0.78F + 0.22F * (worldCos * LIGHT_X + worldSin * LIGHT_Z);
	}

	private static int shade(int rgb, float brightness, float whiten, int alpha) {
		float red = ((rgb >> 16) & 0xFF) / 255.0F * brightness;
		float green = ((rgb >> 8) & 0xFF) / 255.0F * brightness;
		float blue = (rgb & 0xFF) / 255.0F * brightness;
		red += (1.0F - red) * whiten;
		green += (1.0F - green) * whiten;
		blue += (1.0F - blue) * whiten;
		return (alpha << 24) | (channel(red) << 16) | (channel(green) << 8) | channel(blue);
	}

	private static int channel(float value) {
		return Math.max(0, Math.min(255, Math.round(value * 255.0F)));
	}

	private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, int argb) {
		consumer.addVertex(pose, x, y, z).setColor(argb);
	}
}
