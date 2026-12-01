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

/**
 * A pair of feathered wings on the local player's back, visible in third
 * person.
 *
 * <p>Like the conical hat this cosmetic never touches the player model: the
 * feathers are flat quads submitted through the debug-quads pipeline after the
 * entities. Each wing is a fan of five feathers whose angles are fixed, so a
 * frame only writes vertices and allocates nothing. The flap is a small
 * rotation of every feather around the spine axis, driven by the player's tick
 * counter so it keeps moving while the game is paused and lines up with the
 * walk cycle.</p>
 *
 * <p>Nothing here is sent to the server and nothing is drawn in first person,
 * spectator mode, while invisible or during elytra flight, where the vanilla
 * wings would be covered anyway.</p>
 */
public final class WingsFeature extends Feature {
	public static final String ID = "wings";

	private static final int FEATHERS = 6;
	private static final float ROOT_BACK = 0.17F;
	private static final float ROOT_SIDE = 0.16F;
	private static final float ROOT_HEIGHT_RATIO = 0.74F;
	private static final float BASE_ANGLE_DEGREES = 54.0F;
	private static final float ANGLE_STEP_DEGREES = 15.0F;
	private static final float BASE_LENGTH = 0.95F;
	private static final float LENGTH_STEP = 0.075F;
	private static final float ROOT_WIDTH = 0.14F;
	private static final float TIP_WIDTH = 0.055F;
	private static final int ALPHA = 220;
	private static final double CULL_DISTANCE_SQR = 64.0D * 64.0D;
	private static final float DEG_TO_RAD = (float) (Math.PI / 180.0D);
	private static final float FLAP_SPEED = 0.12F;
	private static final float FLAP_PHASE = 0.35F;
	private static final float FLAP_AMOUNT = 0.12F;

	public WingsFeature() {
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

		if (player.isSpectator() || player.isInvisible() || player.isSleeping() || player.isFallFlying()) {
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
		double baseX = Mth.lerp(partialTick, player.xOld, player.getX());
		double baseY = feetY + player.getBbHeight() * ROOT_HEIGHT_RATIO;
		double baseZ = Mth.lerp(partialTick, player.zOld, player.getZ());
		double offsetX = baseX - camera.x;
		double offsetY = baseY - camera.y;
		double offsetZ = baseZ - camera.z;

		if (offsetX * offsetX + offsetY * offsetY + offsetZ * offsetZ > CULL_DISTANCE_SQR) {
			return;
		}

		float yaw = player.getYRot() * DEG_TO_RAD;
		float sinYaw = (float) Math.sin(yaw);
		float cosYaw = (float) Math.cos(yaw);
		// Facing +Z at yaw 0, so forward is (-sin, cos) and the player's right
		// hand points to -X, which is (-cos, -sin) on the ground plane.
		float forwardX = -sinYaw;
		float forwardZ = cosYaw;
		float rightX = -cosYaw;
		float rightZ = -sinYaw;
		float size = config.visuals.wingsSize;
		int rgb = config.visuals.wingsColor & 0xFFFFFF;
		float time = player.tickCount + partialTick;

		PoseStack.Pose pose = matrices.last();
		VertexConsumer consumer = consumers.getBuffer(RenderType.debugQuads());

		drawWing(consumer, pose, -1, (float) offsetX, (float) offsetY, (float) offsetZ,
			forwardX, forwardZ, rightX, rightZ, size, time, rgb);
		drawWing(consumer, pose, 1, (float) offsetX, (float) offsetY, (float) offsetZ,
			forwardX, forwardZ, rightX, rightZ, size, time, rgb);
	}

	private static void drawWing(VertexConsumer consumer, PoseStack.Pose pose, int side,
			float offsetX, float offsetY, float offsetZ,
			float forwardX, float forwardZ, float rightX, float rightZ,
			float size, float time, int rgb) {
		float rootX = offsetX + forwardX * (-ROOT_BACK * size) + rightX * side * ROOT_SIDE * size;
		float rootY = offsetY;
		float rootZ = offsetZ + forwardZ * (-ROOT_BACK * size) + rightZ * side * ROOT_SIDE * size;

		for (int index = 0; index < FEATHERS; index++) {
			float progress = index / (float) (FEATHERS - 1);
			float angle = (BASE_ANGLE_DEGREES - ANGLE_STEP_DEGREES * index) * DEG_TO_RAD;
			float flap = Mth.sin(time * FLAP_SPEED + index * FLAP_PHASE) * FLAP_AMOUNT;
			float cosFlap = Mth.cos(flap);
			float sinFlap = Mth.sin(flap);
			float dirRight = Mth.cos(angle);
			float dirUp = Mth.sin(angle);
			// Rotate the feather around the spine axis, which is the forward
			// vector; in the right/up plane that is a plain 2D rotation.
			float rotRight = dirRight * cosFlap - dirUp * sinFlap;
			float rotUp = dirRight * sinFlap + dirUp * cosFlap;
			float length = (BASE_LENGTH - LENGTH_STEP * index) * size;
			float tipRight = side * rotRight * length;
			float tipUp = rotUp * length;
			// The width axis is the feather direction turned 90° in the same
			// plane, so the quad stays flat and never twists.
			float perpRight = side * -rotUp;
			float perpUp = rotRight;
			float rootHalf = ROOT_WIDTH * size * 0.5F;
			float tipHalf = TIP_WIDTH * size * 0.5F;
			// A feather is brighter at the tip, which reads as a lit edge
			// without a texture or a second pass.
			int rootColor = shade(rgb, 0.66F + 0.10F * (1.0F - progress));
			int tipColor = shade(rgb, 0.98F);

			float leftRoot = rootX + rightX * (perpRight * rootHalf);
			float leftRootY = rootY + perpUp * rootHalf;
			float leftRootZ = rootZ + rightZ * (perpRight * rootHalf);
			float rightRoot = rootX - rightX * (perpRight * rootHalf);
			float rightRootY = rootY - perpUp * rootHalf;
			float rightRootZ = rootZ - rightZ * (perpRight * rootHalf);
			float leftTip = rootX + rightX * (tipRight + perpRight * tipHalf);
			float leftTipY = rootY + tipUp + perpUp * tipHalf;
			float leftTipZ = rootZ + rightZ * (tipRight + perpRight * tipHalf);
			float rightTip = rootX + rightX * (tipRight - perpRight * tipHalf);
			float rightTipY = rootY + tipUp - perpUp * tipHalf;
			float rightTipZ = rootZ + rightZ * (tipRight - perpRight * tipHalf);

			// Both windings: a flat quad is invisible from one side, and the
			// camera can orbit either way around the player.
			feather(consumer, pose,
				leftRoot, leftRootY, leftRootZ,
				rightRoot, rightRootY, rightRootZ,
				rightTip, rightTipY, rightTipZ,
				leftTip, leftTipY, leftTipZ, rootColor, tipColor);
		}
	}

	/** Four corners plus a root/tip colour pair, emitted with both windings. */
	private static void feather(VertexConsumer consumer, PoseStack.Pose pose,
			float ax, float ay, float az,
			float bx, float by, float bz,
			float cx, float cy, float cz,
			float dx, float dy, float dz, int rootColor, int tipColor) {
		vertex(consumer, pose, ax, ay, az, rootColor);
		vertex(consumer, pose, bx, by, bz, rootColor);
		vertex(consumer, pose, cx, cy, cz, tipColor);
		vertex(consumer, pose, dx, dy, dz, tipColor);
		vertex(consumer, pose, ax, ay, az, rootColor);
		vertex(consumer, pose, dx, dy, dz, tipColor);
		vertex(consumer, pose, cx, cy, cz, tipColor);
		vertex(consumer, pose, bx, by, bz, rootColor);
	}

	private static int shade(int rgb, float brightness) {
		int red = channel(((rgb >> 16) & 0xFF) / 255.0F * brightness);
		int green = channel(((rgb >> 8) & 0xFF) / 255.0F * brightness);
		int blue = channel((rgb & 0xFF) / 255.0F * brightness);
		return (ALPHA << 24) | (red << 16) | (green << 8) | blue;
	}

	private static int channel(float value) {
		return Math.max(0, Math.min(255, Math.round(value * 255.0F)));
	}

	private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, int argb) {
		consumer.addVertex(pose, x, y, z).setColor(argb);
	}
}
