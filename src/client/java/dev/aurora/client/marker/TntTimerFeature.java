package dev.aurora.client.marker;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import dev.aurora.client.feature.FeatureManager;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Countdown card over every primed TNT within range.
 *
 * <p>The fuse is already synced to the client, so the feature only reads it:
 * nothing is sent, predicted or automated. A card is drawn only while a
 * collider ray from the eye to the entity is unobstructed, so terrain hides the
 * card exactly as it hides the TNT.</p>
 *
 * <p>The tick pass selects at most {@value #MAX_TNT} entities and rebuilds a
 * string only when the displayed tenth changes. The frame pass interpolates the
 * anchor and projects it into cached pixels; the HUD layer copies nothing.</p>
 */
public final class TntTimerFeature extends Feature {
	public static final String ID = "tnt_timer";

	private static final int MAX_TNT = 16;
	private static final double ANCHOR_LIFT = 1.2D;
	/** Fuse ticks below this show the urgent colour; the fuse is 20 ticks per second. */
	private static final int URGENT_FUSE = 20;
	private static final int URGENT_COLOR = 0xFF5A5A;
	private static final int DOT_SIZE = 5;
	private static final int DOT_GAP = 2;
	private static final int TEXT_LIFT = 4;

	private final Consumer<WorldRenderContext> renderTask = this::render;
	private final Consumer<GuiGraphics> labelTask = this::renderLabels;

	private final Matrix4f viewProjection = new Matrix4f();
	private final Vector4f scratch = new Vector4f();
	private final float[] pixel = new float[2];

	/** Reused query list and predicate, so a tick allocates neither. */
	private final List<PrimedTnt> found = new ArrayList<>();
	private final Predicate<PrimedTnt> filter = this::accept;
	private Player queryPlayer;
	private double queryRadiusSqr;

	private final PrimedTnt[] entities = new PrimedTnt[MAX_TNT];
	private final int[] ids = new int[MAX_TNT];
	private final double[] distances = new double[MAX_TNT];
	private int count;

	private final int[] tenths = new int[MAX_TNT];
	private final int[] textIds = new int[MAX_TNT];
	private final String[] texts = new String[MAX_TNT];
	private final int[] textWidths = new int[MAX_TNT];
	private final boolean[] visible = new boolean[MAX_TNT];
	private final float[] labelX = new float[MAX_TNT];
	private final float[] labelY = new float[MAX_TNT];
	private final boolean[] labelVisible = new boolean[MAX_TNT];

	private AuroraConfig.Markers markers;

	public TntTimerFeature() {
		super(ID, FeatureCategory.WORLD, false);
	}

	/** Subscribes to the world render pass. Called once from the composition root. */
	public void install(FeatureManager features) {
		WorldRenderEvents.AFTER_ENTITIES.register(context -> features.runGuarded(this, renderTask, context));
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

		queryPlayer = player;
		double radius = settings.tntDistance;
		queryRadiusSqr = radius * radius;

		AABB box = new AABB(player.getX() - radius, player.getY() - radius, player.getZ() - radius,
			player.getX() + radius, player.getY() + radius, player.getZ() + radius);
		found.clear();
		client.level.getEntities(EntityType.TNT, box, filter, found);

		count = 0;
		for (int index = 0; index < found.size(); index++) {
			insert(found.get(index));
		}

		Vec3 eye = player.getEyePosition();
		Font font = client.font;

		for (int index = 0; index < count; index++) {
			PrimedTnt tnt = entities[index];
			int fuse = tnt.getFuse();
			int slotTenths = fuse / 2;

			if (textIds[index] != ids[index] || tenths[index] != slotTenths) {
				textIds[index] = ids[index];
				tenths[index] = slotTenths;
				texts[index] = String.format(Locale.ROOT, "%.1f s", slotTenths / 10.0F);
				textWidths[index] = font.width(texts[index]);
			}

			Vec3 anchor = new Vec3(tnt.getX(), tnt.getY() + ANCHOR_LIFT, tnt.getZ());
			visible[index] = client.level.clip(new ClipContext(eye, anchor,
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
		}
	}

	/** Drops every tracked entity and cached string; used on disable and disconnect. */
	public void clearState() {
		count = 0;
		found.clear();

		for (int index = 0; index < MAX_TNT; index++) {
			entities[index] = null;
			ids[index] = 0;
			tenths[index] = -1;
			textIds[index] = 0;
			texts[index] = null;
			textWidths[index] = 0;
			visible[index] = false;
			labelVisible[index] = false;
		}
	}

	/**
	 * Keeps the nearest {@value #MAX_TNT} entities in distance order, ties broken
	 * by entity id, so the tracked set is deterministic when the cap is reached.
	 */
	private void insert(PrimedTnt tnt) {
		double distance = tnt.distanceToSqr(queryPlayer);
		int id = tnt.getId();
		int index;

		if (count < MAX_TNT) {
			index = count;
			count++;
		} else {
			index = MAX_TNT - 1;

			if (!closer(distance, id, distances[index], ids[index])) {
				return;
			}
		}

		while (index > 0 && closer(distance, id, distances[index - 1], ids[index - 1])) {
			entities[index] = entities[index - 1];
			ids[index] = ids[index - 1];
			distances[index] = distances[index - 1];
			index--;
		}

		entities[index] = tnt;
		ids[index] = id;
		distances[index] = distance;
	}

	private static boolean closer(double distance, int id, double otherDistance, int otherId) {
		return distance < otherDistance || (distance == otherDistance && id < otherId);
	}

	private void render(WorldRenderContext context) {
		if (!isEnabled()) {
			return;
		}

		AuroraConfig.Markers settings = markers;

		if (settings == null || count == 0) {
			return;
		}

		PoseStack matrices = context.matrixStack();

		if (matrices == null) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		int guiWidth = minecraft.getWindow().getGuiScaledWidth();
		int guiHeight = minecraft.getWindow().getGuiScaledHeight();
		viewProjection.set(context.projectionMatrix()).mul(context.positionMatrix());
		Vec3 camera = context.camera().getPosition();
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(false);
		boolean dot = settings.tntDot;

		for (int index = 0; index < count; index++) {
			labelVisible[index] = false;
			PrimedTnt tnt = entities[index];

			if (tnt == null || !tnt.isAlive() || !visible[index] || texts[index] == null) {
				continue;
			}

			double x = Mth.lerp(partialTick, tnt.xOld, tnt.getX());
			double y = Mth.lerp(partialTick, tnt.yOld, tnt.getY()) + ANCHOR_LIFT;
			double z = Mth.lerp(partialTick, tnt.zOld, tnt.getZ());

			if (MarkerProjection.project(viewProjection, scratch, x, y, z,
				camera.x, camera.y, camera.z, guiWidth, guiHeight, pixel) != MarkerProjection.State.VISIBLE) {
				continue;
			}

			int groupWidth = dot ? DOT_SIZE + DOT_GAP + textWidths[index] : textWidths[index];
			labelX[index] = pixel[0] - groupWidth * 0.5F;
			labelY[index] = pixel[1] - TEXT_LIFT;
			labelVisible[index] = true;
		}
	}

	/** Draws the cached cards; called from the HUD layer after vanilla's chat. */
	public void renderLabels(GuiGraphics graphics) {
		if (!isEnabled()) {
			return;
		}

		AuroraConfig.Markers settings = markers;

		if (settings == null) {
			return;
		}

		Font font = Minecraft.getInstance().font;
		int normal = 0xFF000000 | (settings.tntColor & 0xFFFFFF);
		boolean dot = settings.tntDot;

		for (int index = 0; index < count; index++) {
			if (!labelVisible[index] || texts[index] == null) {
				continue;
			}

			int argb = tenths[index] < URGENT_FUSE / 2 ? URGENT_COLOR : normal;
			int x = Math.round(labelX[index]);
			int y = Math.round(labelY[index]);

			if (dot) {
				graphics.fill(x, y + 2, x + DOT_SIZE, y + 2 + DOT_SIZE, argb);
				graphics.drawString(font, texts[index], x + DOT_SIZE + DOT_GAP, y, argb, true);
			} else {
				graphics.drawString(font, texts[index], x, y, argb, true);
			}
		}
	}

	private boolean accept(PrimedTnt tnt) {
		return tnt.isAlive() && tnt.distanceToSqr(queryPlayer) <= queryRadiusSqr;
	}
}
