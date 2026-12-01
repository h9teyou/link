package dev.aurora.client.marker;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import dev.aurora.client.feature.FeatureManager;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.Arrays;
import java.util.function.Consumer;

/**
 * Player-placed beams with a distance label.
 *
 * <p>Waypoints are local and stored in the config, keyed by a monotonic id and a
 * dimension id. Nothing is shared or tracked: pressing the key marks the block
 * the player is looking at, or removes the nearest marker when no block is
 * targeted.</p>
 *
 * <p>The beam is submitted through {@code RenderType.debugQuads()} in the entity
 * phase, so the vanilla pipeline depth-tests it against terrain and clouds. The
 * label is a cached string projected into a cached pixel; the HUD layer copies
 * nothing.</p>
 */
public final class WaypointsFeature extends Feature {
	public static final String ID = "waypoints";

	/** Both the fade range and the cull distance: beyond this the beam is invisible. */
	private static final double CULL_DISTANCE = 192.0D;
	/** Squared radius for "the same block" removal; 2 blocks. */
	private static final double REMOVE_RADIUS_SQR = 4.0D;
	private static final float BEAM_HALF_WIDTH = 0.35F;
	private static final int TEXT_LIFT = 4;
	private static final int MAX = AuroraConfig.MAX_WAYPOINTS;

	private final Consumer<WorldRenderContext> renderTask = this::render;
	private final Consumer<GuiGraphics> labelTask = this::renderLabels;

	private final Matrix4f viewProjection = new Matrix4f();
	private final Vector4f scratch = new Vector4f();
	private final float[] pixel = new float[2];

	private final int[] slotIds = new int[MAX];
	private final int[] slotX = new int[MAX];
	private final int[] slotY = new int[MAX];
	private final int[] slotZ = new int[MAX];
	private final int[] metres = new int[MAX];
	private final String[] texts = new String[MAX];
	private final int[] widths = new int[MAX];
	private final float[] labelX = new float[MAX];
	private final float[] labelY = new float[MAX];
	private final boolean[] labelVisible = new boolean[MAX];
	private boolean labelsCache = true;
	private int count;

	private AuroraConfig.Markers markers;
	private KeyMapping key;

	public WaypointsFeature() {
		super(ID, FeatureCategory.WORLD, false);
	}

	/** Subscribes to the world render pass. Called once from the composition root. */
	public void install(FeatureManager features) {
		WorldRenderEvents.AFTER_ENTITIES.register(context -> features.runGuarded(this, renderTask, context));
	}

	/** Injected once at startup, the same pattern as the zoom key. */
	public void setKey(KeyMapping mapping) {
		key = mapping;
	}

	/** The cached label draw, handed to the HUD layer once at install time. */
	public Consumer<GuiGraphics> labelTask() {
		return labelTask;
	}

	@Override
	public void applyConfig(AuroraConfig config) {
		markers = config.markers;
		clearState();
	}

	@Override
	protected void onDisable() {
		clearState();
	}

	@Override
	public void tick(Minecraft client) {
		if (!isEnabled()) {
			return;
		}

		AuroraConfig.Markers settings = markers;
		Player player = client.player;

		if (settings == null || player == null || client.level == null) {
			clearState();
			return;
		}

		if (labelsCache != settings.waypointLabels) {
			labelsCache = settings.waypointLabels;
			Arrays.fill(slotIds, 0);
		}

		String dimension = client.level.dimension().location().toString();
		Vec3 eye = player.getEyePosition();
		int slots = 0;

		for (int index = 0; index < settings.waypoints.size() && slots < MAX; index++) {
			AuroraConfig.Waypoint waypoint = settings.waypoints.get(index);

			if (waypoint == null || !dimension.equals(waypoint.dimension)) {
				continue;
			}

			double centreX = waypoint.x + 0.5D;
			double centreY = waypoint.y + 0.5D;
			double centreZ = waypoint.z + 0.5D;
			int metre = (int) Math.round(Math.sqrt(eye.distanceToSqr(centreX, centreY, centreZ)));

			if (slotIds[slots] != waypoint.id || metres[slots] != metre) {
				slotIds[slots] = waypoint.id;
				metres[slots] = metre;
				texts[slots] = settings.waypointLabels ? metre + " m" : null;
				widths[slots] = settings.waypointLabels ? client.font.width(texts[slots]) : 0;
			}

			slotX[slots] = waypoint.x;
			slotY[slots] = waypoint.y;
			slotZ[slots] = waypoint.z;
			slots++;
		}

		count = slots;
	}

	/** Handles one press of the waypoint key; called from the client tick drain. */
	public void onKeyPressed(Minecraft client) {
		if (!isEnabled()) {
			return;
		}

		AuroraConfig.Markers settings = markers;
		Player player = client.player;

		if (settings == null || player == null || client.level == null) {
			return;
		}

		HitResult hit = client.hitResult;

		if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
			BlockHitResult blockHit = (BlockHitResult) hit;
			double centreX = blockHit.getBlockPos().getX() + 0.5D;
			double centreY = blockHit.getBlockPos().getY() + 0.5D;
			double centreZ = blockHit.getBlockPos().getZ() + 0.5D;
			String dimension = client.level.dimension().location().toString();
			int nearest = -1;
			double best = REMOVE_RADIUS_SQR;

			for (int index = 0; index < settings.waypoints.size(); index++) {
				AuroraConfig.Waypoint waypoint = settings.waypoints.get(index);

				if (waypoint == null || !dimension.equals(waypoint.dimension)) {
					continue;
				}

				double dx = waypoint.x + 0.5D - centreX;
				double dy = waypoint.y + 0.5D - centreY;
				double dz = waypoint.z + 0.5D - centreZ;
				double distance = dx * dx + dy * dy + dz * dz;

				if (distance <= REMOVE_RADIUS_SQR && (nearest < 0 || distance < best)) {
					best = distance;
					nearest = index;
				}
			}

			if (nearest >= 0) {
				settings.waypoints.remove(nearest);
				clearState();
				save();
				feedback(player, "message.aurora.waypoint_removed");
				return;
			}

			if (settings.waypoints.size() >= MAX) {
				feedback(player, "message.aurora.waypoint_full");
				return;
			}

			AuroraConfig.Waypoint waypoint = new AuroraConfig.Waypoint();
			waypoint.x = blockHit.getBlockPos().getX();
			waypoint.y = blockHit.getBlockPos().getY();
			waypoint.z = blockHit.getBlockPos().getZ();
			waypoint.dimension = dimension;
			waypoint.id = nextId(settings);
			settings.waypoints.add(waypoint);
			clearState();
			save();
			feedback(player, "message.aurora.waypoint_added");
		} else if (!settings.waypoints.isEmpty()) {
			// No block in reach: remove the nearest marker so a waypoint in an
			// unloaded chunk or another dimension is not stranded.
			settings.waypoints.remove(nearestByDistance(settings, player));
			clearState();
			save();
			feedback(player, "message.aurora.waypoint_removed");
		} else {
			feedback(player, "message.aurora.waypoint_no_block");
		}
	}

	/** Drops every cached slot; used on disable, disconnect and list mutation. */
	public void clearState() {
		count = 0;

		for (int index = 0; index < MAX; index++) {
			slotIds[index] = 0;
			metres[index] = -1;
			texts[index] = null;
			widths[index] = 0;
			labelVisible[index] = false;
		}
	}

	private void render(WorldRenderContext context) {
		if (!isEnabled()) {
			return;
		}

		AuroraConfig.Markers settings = markers;
		PoseStack matrices = context.matrixStack();

		if (settings == null || matrices == null || count == 0) {
			return;
		}

		MultiBufferSource consumers = context.consumers();

		if (consumers == null) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		int guiWidth = minecraft.getWindow().getGuiScaledWidth();
		int guiHeight = minecraft.getWindow().getGuiScaledHeight();
		viewProjection.set(context.projectionMatrix()).mul(context.positionMatrix());
		Vec3 camera = context.camera().getPosition();
		int rgb = settings.waypointColor & 0xFFFFFF;
		float opacity = settings.waypointOpacity;
		float height = settings.waypointHeight;
		boolean labels = settings.waypointLabels;
		PoseStack.Pose pose = matrices.last();
		VertexConsumer consumer = null;

		for (int index = 0; index < count; index++) {
			labelVisible[index] = false;

			double baseX = slotX[index] + 0.5D;
			double baseY = slotY[index];
			double baseZ = slotZ[index] + 0.5D;
			double offsetX = baseX - camera.x;
			double offsetY = baseY - camera.y;
			double offsetZ = baseZ - camera.z;
			double distance = Math.sqrt(offsetX * offsetX + offsetY * offsetY + offsetZ * offsetZ);

			if (distance <= CULL_DISTANCE) {
				float fade = (float) (1.0D - distance / CULL_DISTANCE);
				int alpha = Math.round(opacity * fade * 255.0F);

				if (alpha > 1) {
					if (consumer == null) {
						consumer = consumers.getBuffer(RenderType.debugQuads());
					}

					beam(consumer, pose, (float) offsetX, (float) offsetY, (float) offsetZ,
						height, (alpha << 24) | rgb, rgb);
				}
			}

			if (!labels || texts[index] == null) {
				continue;
			}

			MarkerProjection.State state = MarkerProjection.project(viewProjection, scratch,
				baseX, baseY + height, baseZ, camera.x, camera.y, camera.z,
				guiWidth, guiHeight, pixel);

			if (state != MarkerProjection.State.VISIBLE) {
				// Standing under a tall beam puts its top out of frame; the base
				// is always near the player, so the distance stays readable.
				state = MarkerProjection.project(viewProjection, scratch,
					baseX, baseY, baseZ, camera.x, camera.y, camera.z,
					guiWidth, guiHeight, pixel);
			}

			if (state == MarkerProjection.State.VISIBLE) {
				labelX[index] = pixel[0] - widths[index] * 0.5F;
				labelY[index] = pixel[1] - TEXT_LIFT;
				labelVisible[index] = true;
			}
		}
	}

	/** Two perpendicular quads, translucent at the base and transparent at the top. */
	private static void beam(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z,
			float height, int baseArgb, int topArgb) {
		float half = BEAM_HALF_WIDTH;

		consumer.addVertex(pose, x - half, y, z).setColor(baseArgb);
		consumer.addVertex(pose, x + half, y, z).setColor(baseArgb);
		consumer.addVertex(pose, x + half, y + height, z).setColor(topArgb);
		consumer.addVertex(pose, x - half, y + height, z).setColor(topArgb);

		consumer.addVertex(pose, x, y, z - half).setColor(baseArgb);
		consumer.addVertex(pose, x, y, z + half).setColor(baseArgb);
		consumer.addVertex(pose, x, y + height, z + half).setColor(topArgb);
		consumer.addVertex(pose, x, y + height, z - half).setColor(topArgb);
	}

	/** Draws the cached distance labels; called from the HUD layer after chat. */
	public void renderLabels(GuiGraphics graphics) {
		if (!isEnabled()) {
			return;
		}

		AuroraConfig.Markers settings = markers;

		if (settings == null || !settings.waypointLabels) {
			return;
		}

		Font font = Minecraft.getInstance().font;
		int argb = 0xFF000000 | (settings.waypointColor & 0xFFFFFF);

		for (int index = 0; index < count; index++) {
			if (!labelVisible[index] || texts[index] == null) {
				continue;
			}

			graphics.drawString(font, texts[index], Math.round(labelX[index]),
				Math.round(labelY[index]), argb, true);
		}
	}

	private static int nextId(AuroraConfig.Markers settings) {
		int highest = 0;

		for (AuroraConfig.Waypoint waypoint : settings.waypoints) {
			if (waypoint != null) {
				highest = Math.max(highest, waypoint.id);
			}
		}

		return highest + 1;
	}

	private static int nearestByDistance(AuroraConfig.Markers settings, Player player) {
		int nearest = 0;
		double best = Double.MAX_VALUE;

		for (int index = 0; index < settings.waypoints.size(); index++) {
			AuroraConfig.Waypoint waypoint = settings.waypoints.get(index);

			if (waypoint == null) {
				continue;
			}

			double distance = player.distanceToSqr(waypoint.x + 0.5D, waypoint.y + 0.5D, waypoint.z + 0.5D);

			if (distance < best) {
				best = distance;
				nearest = index;
			}
		}

		return nearest;
	}

	private static void save() {
		AuroraClient.get().configManager().saveDebounced();
	}

	private static void feedback(Player player, String key) {
		player.displayClientMessage(Component.translatable(key), true);
	}
}
