package dev.aurora.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.Util;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;

/**
 * Expanding ring at the local player's feet when they jump.
 *
 * <p>The ring is stored where the jump happened and does not follow the player,
 * so it reads as a shockwave on the ground. Geometry is a flat quad strip in
 * world space, submitted once through {@code RenderType.debugQuads()} in the
 * entity phase; that pipeline is already a culled-off, translucent
 * {@code POSITION_COLOR} pass, so no custom render type or shader is needed.</p>
 *
 * <p>The angle table is built once, the state is a fixed primitive array, and a
 * frame writes at most a few hundred vertices. Nothing allocates while the
 * effect is running.</p>
 */
public final class JumpCircleFeature extends Feature {
	public static final String ID = "jump_circle";

	private static final int MAX_RINGS = 6;
	private static final int SEGMENTS = 40;
	private static final float LIFE_SECONDS = 0.55F;
	private static final float START_RADIUS = 0.3F;
	private static final float GROWTH = 0.75F;
	private static final float INNER_RATIO = 0.82F;
	private static final float GROUND_OFFSET = 0.03F;
	private static final int PEAK_ALPHA = 190;
	private static final double CULL_DISTANCE_SQR = 96.0D * 96.0D;

	private static final float[] COS = new float[SEGMENTS + 1];
	private static final float[] SIN = new float[SEGMENTS + 1];

	static {
		for (int index = 0; index <= SEGMENTS; index++) {
			double angle = Math.PI * 2.0D * index / SEGMENTS;
			COS[index] = (float) Math.cos(angle);
			SIN[index] = (float) Math.sin(angle);
		}
	}

	private final float[] ringX = new float[MAX_RINGS];
	private final float[] ringY = new float[MAX_RINGS];
	private final float[] ringZ = new float[MAX_RINGS];
	/** Wall-clock start in milliseconds; 0 marks an unused slot. */
	private final long[] ringStart = new long[MAX_RINGS];
	private int next;

	public JumpCircleFeature() {
		super(ID, FeatureCategory.WORLD, false);
	}

	/** Subscribes to the world render pass. Called once from the composition root. */
	public void install() {
		WorldRenderEvents.AFTER_ENTITIES.register(this::render);
	}

	/** Records a ring at the player's feet. Called from the jump mixin. */
	public void onJump(Player player) {
		if (!isEnabled()) {
			return;
		}

		int index = next;
		next = (next + 1) % MAX_RINGS;
		ringX[index] = (float) player.getX();
		ringY[index] = (float) player.getY();
		ringZ[index] = (float) player.getZ();
		ringStart[index] = Util.getMillis();
	}

	@Override
	protected void onDisable() {
		Arrays.fill(ringStart, 0L);
	}

	private void render(WorldRenderContext context) {
		if (!isEnabled()) {
			return;
		}

		AuroraConfig config = AuroraClient.configOrNull();
		MultiBufferSource consumers = context.consumers();
		PoseStack matrices = context.matrixStack();

		if (config == null || consumers == null || matrices == null) {
			return;
		}

		Vec3 camera = context.camera().getPosition();
		int rgb = config.visuals.jumpCircleColor & 0xFFFFFF;
		float radiusScale = config.visuals.jumpCircleRadius;
		long now = Util.getMillis();
		long lifetime = (long) (LIFE_SECONDS * 1000.0F);
		VertexConsumer consumer = null;
		PoseStack.Pose pose = matrices.last();

		for (int index = 0; index < MAX_RINGS; index++) {
			long start = ringStart[index];

			if (start == 0L) {
				continue;
			}

			long elapsed = now - start;

			if (elapsed < 0L || elapsed >= lifetime) {
				ringStart[index] = 0L;
				continue;
			}

			float offsetX = ringX[index] - (float) camera.x;
			float offsetY = ringY[index] + GROUND_OFFSET - (float) camera.y;
			float offsetZ = ringZ[index] - (float) camera.z;
			double distanceSqr = (double) offsetX * offsetX + (double) offsetY * offsetY
				+ (double) offsetZ * offsetZ;

			if (distanceSqr > CULL_DISTANCE_SQR) {
				continue;
			}

			float progress = (float) elapsed / (float) lifetime;
			float fade = 1.0F - progress;
			int alpha = Math.round(PEAK_ALPHA * fade * fade);

			if (alpha <= 1) {
				continue;
			}

			if (consumer == null) {
				consumer = consumers.getBuffer(RenderType.debugQuads());
			}

			float outer = (START_RADIUS + GROWTH * progress) * radiusScale;
			float inner = outer * INNER_RATIO;
			int argb = (alpha << 24) | rgb;

			for (int segment = 0; segment < SEGMENTS; segment++) {
				quad(consumer, pose, offsetX, offsetY, offsetZ, inner, outer,
					COS[segment], SIN[segment], COS[segment + 1], SIN[segment + 1], argb);
			}
		}
	}

	private static void quad(VertexConsumer consumer, PoseStack.Pose pose, float offsetX, float offsetY,
			float offsetZ, float inner, float outer, float cos0, float sin0, float cos1, float sin1,
			int argb) {
		vertex(consumer, pose, offsetX + cos0 * inner, offsetY, offsetZ + sin0 * inner, argb);
		vertex(consumer, pose, offsetX + cos0 * outer, offsetY, offsetZ + sin0 * outer, argb);
		vertex(consumer, pose, offsetX + cos1 * outer, offsetY, offsetZ + sin1 * outer, argb);
		vertex(consumer, pose, offsetX + cos1 * inner, offsetY, offsetZ + sin1 * inner, argb);
	}

	private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, int argb) {
		consumer.addVertex(pose, x, y, z).setColor(argb);
	}
}
