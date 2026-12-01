package dev.aurora.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Draws the targeted-block outline as camera-facing quads.
 *
 * <p>Vanilla draws the outline with {@code RenderType.lines()}, but 1.21.8 has no
 * working line width: {@code RenderSystem#lineWidth} only stores a value that no
 * pipeline reads, and the core profile clamps lines to one pixel anyway. A
 * thicker outline therefore has to be geometry. Every edge becomes a quad whose
 * normal points at the camera, and the quad width grows with the distance to the
 * block, so the line keeps a constant thickness on screen.</p>
 *
 * <p>The bounding box is eased when the target moves, so the outline glides from
 * block to block instead of snapping. Shapes that are not full cubes (stairs,
 * fences, panes) are drawn exactly and never eased: interpolating their voxel
 * shape would put edges where the block has none.</p>
 *
 * <p>All state lives in one instance and every buffer is reused, so a frame of
 * outlining allocates nothing.</p>
 */
public final class BlockOutlineRenderer {
	/**
	 * World units of line width per screen pixel per block of distance, at the
	 * default field of view. A constant is enough here: the outline is a HUD-like
	 * hint, and reading the live projection would need an accessor for a value
	 * that changes the width by a fraction of a pixel.
	 */
	private static final double PIXEL_WIDTH = 0.0018D;
	/** Moving further than this snaps instead of gliding. */
	private static final double SNAP_DISTANCE = 4.0D;
	private static final double EASE_RATE = 26.0D;
	private static final double MINIMUM_DISTANCE = 0.5D;

	private static final BlockOutlineRenderer INSTANCE = new BlockOutlineRenderer();

	private final EdgeSink sink = new EdgeSink();

	private double minX;
	private double minY;
	private double minZ;
	private double maxX;
	private double maxY;
	private double maxZ;

	private boolean primed;
	private long lastNanos;

	private BlockOutlineRenderer() {
	}

	public static BlockOutlineRenderer get() {
		return INSTANCE;
	}

	/**
	 * @param poseStack the world pose, already relative to the camera
	 * @param consumer  a {@code POSITION_COLOR} quad buffer
	 * @param shape     the shape of the targeted block, in block-local space
	 * @param pos       the targeted block
	 * @param camera    the camera position in world space
	 * @param argb      the outline colour
	 * @param thickness desired width in screen pixels
	 * @param smooth    whether the outline may glide between blocks
	 */
	public void render(PoseStack poseStack, VertexConsumer consumer, VoxelShape shape, BlockPos pos,
			Vec3 camera, int argb, float thickness, boolean smooth) {
		if (shape.isEmpty()) {
			return;
		}

		AABB bounds = shape.bounds();
		double targetMinX = pos.getX() + bounds.minX;
		double targetMinY = pos.getY() + bounds.minY;
		double targetMinZ = pos.getZ() + bounds.minZ;
		double targetMaxX = pos.getX() + bounds.maxX;
		double targetMaxY = pos.getY() + bounds.maxY;
		double targetMaxZ = pos.getZ() + bounds.maxZ;

		boolean cubic = Block.isShapeFullBlock(shape);
		double delta = frameDelta();
		double travel = centreDistance(targetMinX, targetMinY, targetMinZ, targetMaxX, targetMaxY, targetMaxZ);

		if (!cubic || !smooth || !primed || travel > SNAP_DISTANCE) {
			minX = targetMinX;
			minY = targetMinY;
			minZ = targetMinZ;
			maxX = targetMaxX;
			maxY = targetMaxY;
			maxZ = targetMaxZ;
			primed = cubic;
		} else {
			double step = 1.0D - Math.exp(-EASE_RATE * delta);
			minX += (targetMinX - minX) * step;
			minY += (targetMinY - minY) * step;
			minZ += (targetMinZ - minZ) * step;
			maxX += (targetMaxX - maxX) * step;
			maxY += (targetMaxY - maxY) * step;
			maxZ += (targetMaxZ - maxZ) * step;
		}

		double centreX = (minX + maxX) * 0.5D - camera.x;
		double centreY = (minY + maxY) * 0.5D - camera.y;
		double centreZ = (minZ + maxZ) * 0.5D - camera.z;
		double distance = Math.sqrt(centreX * centreX + centreY * centreY + centreZ * centreZ);

		sink.consumer = consumer;
		sink.pose = poseStack.last();
		sink.argb = argb;
		sink.halfWidth = thickness * 0.5D * PIXEL_WIDTH * Math.max(MINIMUM_DISTANCE, distance);

		if (cubic) {
			sink.offsetX = -camera.x;
			sink.offsetY = -camera.y;
			sink.offsetZ = -camera.z;
			sink.consume(minX, minY, minZ, maxX, minY, minZ);
			sink.consume(minX, minY, maxZ, maxX, minY, maxZ);
			sink.consume(minX, maxY, minZ, maxX, maxY, minZ);
			sink.consume(minX, maxY, maxZ, maxX, maxY, maxZ);
			sink.consume(minX, minY, minZ, minX, maxY, minZ);
			sink.consume(maxX, minY, minZ, maxX, maxY, minZ);
			sink.consume(minX, minY, maxZ, minX, maxY, maxZ);
			sink.consume(maxX, minY, maxZ, maxX, maxY, maxZ);
			sink.consume(minX, minY, minZ, minX, minY, maxZ);
			sink.consume(maxX, minY, minZ, maxX, minY, maxZ);
			sink.consume(minX, maxY, minZ, minX, maxY, maxZ);
			sink.consume(maxX, maxY, minZ, maxX, maxY, maxZ);
		} else {
			sink.offsetX = pos.getX() - camera.x;
			sink.offsetY = pos.getY() - camera.y;
			sink.offsetZ = pos.getZ() - camera.z;
			shape.forAllEdges(sink);
		}
	}

	private double centreDistance(double otherMinX, double otherMinY, double otherMinZ,
			double otherMaxX, double otherMaxY, double otherMaxZ) {
		if (!primed) {
			return Double.MAX_VALUE;
		}

		double dx = (minX + maxX - otherMinX - otherMaxX) * 0.5D;
		double dy = (minY + maxY - otherMinY - otherMaxY) * 0.5D;
		double dz = (minZ + maxZ - otherMinZ - otherMaxZ) * 0.5D;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	private double frameDelta() {
		long now = System.nanoTime();
		double delta = lastNanos == 0L ? 0.016D : (now - lastNanos) / 1.0E9D;
		lastNanos = now;
		return Math.max(0.0D, Math.min(delta, 0.05D));
	}

	/** Turns one edge into a quad that faces the camera. */
	private static final class EdgeSink implements Shapes.DoubleLineConsumer {
		private VertexConsumer consumer;
		private PoseStack.Pose pose;
		private double offsetX;
		private double offsetY;
		private double offsetZ;
		private double halfWidth;
		private int argb;

		@Override
		public void consume(double x1, double y1, double z1, double x2, double y2, double z2) {
			double ax = x1 + offsetX;
			double ay = y1 + offsetY;
			double az = z1 + offsetZ;
			double bx = x2 + offsetX;
			double by = y2 + offsetY;
			double bz = z2 + offsetZ;

			double dx = bx - ax;
			double dy = by - ay;
			double dz = bz - az;
			double length = Math.sqrt(dx * dx + dy * dy + dz * dz);

			if (length < 1.0E-6D) {
				return;
			}

			dx /= length;
			dy /= length;
			dz /= length;

			// The pose is camera-relative, so the camera sits at the origin and
			// the vector to it is simply the negated midpoint.
			double mx = (ax + bx) * 0.5D;
			double my = (ay + by) * 0.5D;
			double mz = (az + bz) * 0.5D;
			double view = Math.sqrt(mx * mx + my * my + mz * mz);

			if (view < 1.0E-6D) {
				return;
			}

			double vx = -mx / view;
			double vy = -my / view;
			double vz = -mz / view;

			double sx = dy * vz - dz * vy;
			double sy = dz * vx - dx * vz;
			double sz = dx * vy - dy * vx;
			double side = Math.sqrt(sx * sx + sy * sy + sz * sz);

			if (side < 1.0E-6D) {
				return;
			}

			side = halfWidth / side;
			sx *= side;
			sy *= side;
			sz *= side;

			consumer.addVertex(pose, (float) (ax - sx), (float) (ay - sy), (float) (az - sz)).setColor(argb);
			consumer.addVertex(pose, (float) (ax + sx), (float) (ay + sy), (float) (az + sz)).setColor(argb);
			consumer.addVertex(pose, (float) (bx + sx), (float) (by + sy), (float) (bz + sz)).setColor(argb);
			consumer.addVertex(pose, (float) (bx - sx), (float) (by - sy), (float) (bz - sz)).setColor(argb);
		}
	}
}
