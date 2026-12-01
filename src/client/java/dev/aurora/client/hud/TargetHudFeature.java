package dev.aurora.client.hud;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import dev.aurora.client.feature.FeatureIds;
import dev.aurora.client.feature.FeatureManager;
import dev.aurora.client.marker.MarkerProjection;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * Card for the player under the crosshair.
 *
 * <p>The tick pass tracks {@code Minecraft#crosshairPickEntity}, so the card
 * only exists while the vanilla pick ray actually hits a player; there is no
 * wall-hack, aim assist or client prediction involved. The world pass projects
 * the target's head for the "above head" placement, and the HUD pass draws a
 * cached card. Name, HP and skin are read on the tick, so the frame path never
 * looks an entity up.</p>
 */
public final class TargetHudFeature extends Feature implements HudModule {
	public static final String ID = FeatureIds.TARGET_HUD;

	private static final int PAD = 4;
	private static final int FACE = 10;
	private static final int GAP = 4;
	private static final int HEIGHT = 22;
	private static final int BAR_HEIGHT = 3;
	private static final double HEAD_LIFT = 0.35D;
	private static final float HEALTH_RATE = 12.0F;

	private final Consumer<WorldRenderContext> worldTask = this::renderWorld;
	private final Matrix4f viewProjection = new Matrix4f();
	private final Vector4f scratch = new Vector4f();
	private final float[] pixel = new float[2];
	private final HudStyle.Animation animation = new HudStyle.Animation();

	private AuroraConfig.HudModules settings;
	private AbstractClientPlayer target;
	private String name = "";
	private String hpText = "HP 0.0";
	private float health;
	private float maxHealth = 20.0F;
	private float shownHealth;
	private float headX;
	private float headY;
	private boolean projected;
	private long lastFrameMillis;

	public TargetHudFeature() {
		super(ID, FeatureCategory.HUD, false);
	}

	/** Subscribes to the world pass; called once from the composition root. */
	public void install(FeatureManager features) {
		WorldRenderEvents.AFTER_ENTITIES.register(context -> features.runGuarded(this, worldTask, context));
	}

	@Override
	public void applyConfig(AuroraConfig config) {
		this.settings = config.hudModules;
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

		Entity picked = client.crosshairPickEntity;

		if (!(picked instanceof AbstractClientPlayer player) || player == client.player || !player.isAlive()) {
			clearState();
			return;
		}

		if (target != player) {
			target = player;
			animation.reset();
			lastFrameMillis = 0L;
			shownHealth = 0.0F;
		}

		name = player.getName().getString();
		health = player.getHealth();
		maxHealth = Math.max(1.0F, player.getMaxHealth());
		hpText = String.format(Locale.ROOT, "HP %.1f", health);
	}

	/** Drops the tracked target and its cached projection. */
	public void clearState() {
		target = null;
		name = "";
		hpText = "HP 0.0";
		health = 0.0F;
		shownHealth = 0.0F;
		projected = false;
		headX = 0.0F;
		headY = 0.0F;
		lastFrameMillis = 0L;
		animation.reset();
	}

	@Override
	public AuroraConfig.HudPlacement placement() {
		return settings == null ? null : settings.layout.target;
	}

	@Override
	public int hudWidth(Font font) {
		if (settings == null || target == null) {
			return 0;
		}

		return PAD * 2 + FACE + GAP + Math.max(font.width(name), font.width(hpText)) + GAP;
	}

	@Override
	public int hudHeight(Font font) {
		return settings == null || target == null ? 0 : HEIGHT;
	}

	@Override
	public void renderAt(GuiGraphics graphics, Font font, int x, int y) {
		if (settings == null || target == null) {
			return;
		}

		float appear = animation.next(1.0F, HudStyle.APPEAR_RATE);
		long now = Util.getMillis();
		float delta = lastFrameMillis == 0L ? 0.016F : Math.min(0.1F, (now - lastFrameMillis) / 1000.0F);
		lastFrameMillis = now;
		shownHealth = HudStyle.approach(shownHealth, health, HEALTH_RATE, delta);

		int width = hudWidth(font);
		int drawX = x;

		if (settings.targetHudPlacement == AuroraConfig.TargetHudPlacement.ABOVE_HEAD) {
			if (!projected) {
				return;
			}

			drawX = Math.round(headX - width * 0.5F);
			y = Math.round(headY - HEIGHT);
		}

		Minecraft minecraft = Minecraft.getInstance();
		drawX = Math.max(0, Math.min(drawX, minecraft.getWindow().getGuiScaledWidth() - width));
		y = Math.max(0, Math.min(y, minecraft.getWindow().getGuiScaledHeight() - HEIGHT));
		y += Math.round((1.0F - appear) * 3.0F);

		int accent = 0xFF000000 | (settings.targetColor & 0x00FFFFFF);
		HudStyle.panel(graphics, drawX, y, width, HEIGHT, HudStyle.fade(HudStyle.PANEL, appear),
			HudStyle.fade(HudStyle.mix(HudStyle.PANEL_EDGE, accent, 0.45F), appear));

		int faceX = drawX + PAD;
		int faceY = y + (HEIGHT - FACE) / 2;
		PlayerFaceRenderer.draw(graphics, target.getSkin(), faceX, faceY, FACE);

		int textX = faceX + FACE + GAP;
		int right = drawX + width - PAD;
		graphics.drawString(font, name, textX, y + 4, HudStyle.fade(HudStyle.INK, appear), true);
		String hp = hpText;
		graphics.drawString(font, hp, right - font.width(hp), y + 4, HudStyle.fade(accent, appear), true);

		int barX = textX;
		int barWidth = Math.max(1, right - barX);
		int barY = y + HEIGHT - PAD - BAR_HEIGHT;
		HudStyle.bar(graphics, barX, barY, barWidth, BAR_HEIGHT, shownHealth / maxHealth,
			HudStyle.fade(HudStyle.TRACK, appear), HudStyle.fade(accent, appear));
	}

	/** Projects the target's head once per world frame, only for head mode. */
	private void renderWorld(WorldRenderContext context) {
		if (!isEnabled() || settings == null || target == null) {
			projected = false;
			return;
		}

		if (settings.targetHudPlacement != AuroraConfig.TargetHudPlacement.ABOVE_HEAD) {
			projected = false;
			return;
		}

		PoseStack matrices = context.matrixStack();

		if (matrices == null) {
			projected = false;
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		int guiWidth = minecraft.getWindow().getGuiScaledWidth();
		int guiHeight = minecraft.getWindow().getGuiScaledHeight();
		viewProjection.set(context.projectionMatrix()).mul(context.positionMatrix());
		Vec3 camera = context.camera().getPosition();
		float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(false);
		double x = Mth.lerp(partialTick, target.xOld, target.getX());
		double y = Mth.lerp(partialTick, target.yOld, target.getY()) + target.getBbHeight() + HEAD_LIFT;
		double z = Mth.lerp(partialTick, target.zOld, target.getZ());

		if (MarkerProjection.project(viewProjection, scratch, x, y, z,
			camera.x, camera.y, camera.z, guiWidth, guiHeight, pixel) != MarkerProjection.State.VISIBLE) {
			projected = false;
			return;
		}

		headX = pixel[0];
		headY = pixel[1];
		projected = true;
	}
}
