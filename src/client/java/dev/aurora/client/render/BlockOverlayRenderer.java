package dev.aurora.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Fills the targeted block with a translucent colour.
 *
 * <p>A companion to {@link BlockOutlineRenderer}: the outline marks the edges,
 * this tints the surface. Every box of the voxel shape is drawn as six quads,
 * and only the faces that point at the camera are submitted, so a cube costs
 * three quads and a translucent surface is never blended twice by its own back
 * side.</p>
 *
 * <p>The box is inflated by a fraction of a block before drawing. The fill is
 * coplanar with the block's own faces, and without the offset the depth buffer
 * would make the two flicker against each other. All state is reused, so a
 * frame of overlay allocates nothing.</p>
 */
public final class BlockOverlayRenderer {
	/** Small outward offset that keeps the fill off the block surface. */
	private static final double INFLATE = 0.002D;

	private static final BlockOverlayRenderer INSTANCE = new BlockOverlayRenderer();

	private final FaceSink sink = new FaceSink();

	private BlockOverlayRenderer() {
	}

	public static BlockOverlayRenderer get() {
		return INSTANCE;
	}

	/**
	 * @param poseStack the world pose, already relative to the camera
	 * @param consumer  a {@code POSITION_COLOR} quad buffer
	 * @param shape     the shape of the targeted block, in block-local space
	 * @param pos       the targeted block
	 * @param camera    the camera position in world space
	 * @param argb      the fill colour
	 */
	public void render(PoseStack poseStack, VertexConsumer consumer, VoxelShape shape, BlockPos pos, Vec3 camera,
			int argb) {
		if (shape.isEmpty()) {
			return;
		}

		sink.consumer = consumer;
		sink.pose = poseStack.last();
		sink.offsetX = pos.getX() - camera.x;
		sink.offsetY = pos.getY() - camera.y;
		sink.offsetZ = pos.getZ() - camera.z;
		sink.argb = argb;
		shape.forAllBoxes(sink);
	}

	/** Emits the six faces of one box, skipping the ones that face away. */
	private static final class FaceSink implements Shapes.DoubleLineConsumer {
		private VertexConsumer consumer;
		private PoseStack.Pose pose;
		private double offsetX;
		private double offsetY;
		private double offsetZ;
		private int argb;

		@Override
		public void consume(double x1, double y1, double z1, double x2, double y2, double z2) {
			double minX = x1 - INFLATE + offsetX;
			double minY = y1 - INFLATE + offsetY;
			double minZ = z1 - INFLATE + offsetZ;
			double maxX = x2 + INFLATE + offsetX;
			double maxY = y2 + INFLATE + offsetY;
			double maxZ = z2 + INFLATE + offsetZ;

			// The pose is camera-relative, so the camera sits at the origin and a
			// face is visible when its outward normal points back at the origin.
			if (minY > 0.0D) {
				quad(minX, minY, minZ, minX, minY, maxZ, maxX, minY, maxZ, maxX, minY, minZ);
			}

			if (maxY < 0.0D) {
				quad(minX, maxY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, minX, maxY, maxZ);
			}

			if (minZ > 0.0D) {
				quad(minX, minY, minZ, maxX, minY, minZ, maxX, maxY, minZ, minX, maxY, minZ);
			}

			if (maxZ < 0.0D) {
				quad(minX, minY, maxZ, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, minY, maxZ);
			}

			if (minX > 0.0D) {
				quad(minX, minY, minZ, minX, maxY, minZ, minX, maxY, maxZ, minX, minY, maxZ);
			}

			if (maxX < 0.0D) {
				quad(maxX, minY, minZ, maxX, minY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ);
			}
		}

		private void quad(double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3,
				double z3, double x4, double y4, double z4) {
			vertex(x1, y1, z1);
			vertex(x2, y2, z2);
			vertex(x3, y3, z3);
			vertex(x4, y4, z4);
		}

		private void vertex(double x, double y, double z) {
			consumer.addVertex(pose, (float) x, (float) y, (float) z).setColor(argb);
		}
	}
}
