package dev.aurora.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.aurora.Aurora;
import dev.aurora.client.camera.CameraService;
import dev.aurora.client.camera.HurtCamFeature;
import dev.aurora.client.camera.NoBobFeature;
import dev.aurora.client.camera.ZoomFeature;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.config.ConfigManager;
import dev.aurora.client.feature.FeatureCategory;
import dev.aurora.client.feature.FeatureIds;
import dev.aurora.client.feature.FeatureManager;
import dev.aurora.client.feature.SimpleFeature;
import dev.aurora.client.hud.ArmorHudFeature;
import dev.aurora.client.hud.CrosshairFeature;
import dev.aurora.client.hud.DeathCoordsFeature;
import dev.aurora.client.hud.EffectsHudFeature;
import dev.aurora.client.hud.HitMarkerFeature;
import dev.aurora.client.hud.HudManager;
import dev.aurora.client.hud.HudVisibilityFeature;
import dev.aurora.client.hud.KeystrokesFeature;
import dev.aurora.client.hud.StatsHudFeature;
import dev.aurora.client.hud.TargetHudFeature;
import dev.aurora.client.hud.WatermarkFeature;
import dev.aurora.client.marker.TntTimerFeature;
import dev.aurora.client.marker.WaypointsFeature;
import dev.aurora.client.render.ChinaHatFeature;
import dev.aurora.client.render.HitColorFeature;
import dev.aurora.client.render.WingsFeature;
import dev.aurora.client.render.JumpCircleFeature;
import dev.aurora.client.ui.menu.AuroraMenuScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * Client entrypoint and the only composition root.
 *
 * <p>Everything in Aurora is deliberately client-side: the mod never needs to be
 * installed on a server and must not change gameplay state.</p>
 */
public final class AuroraClient implements ClientModInitializer {
	public static final String KEY_CATEGORY = "key.category.aurora";

	private static AuroraClient instance;

	private final ConfigManager configManager = new ConfigManager();
	private final CameraService cameraService = new CameraService();
	private final FeatureManager featureManager = new FeatureManager(configManager);

	private HitMarkerFeature hitMarker;
	private JumpCircleFeature jumpCircle;
	private KeystrokesFeature keystrokes;
	private TntTimerFeature tntTimer;
	private WaypointsFeature waypoints;
	private TargetHudFeature targetHud;
	private KeyMapping openConfigKey;
	private KeyMapping zoomKey;
	private KeyMapping waypointKey;

	public static AuroraClient get() {
		if (instance == null) {
			throw new IllegalStateException("AuroraClient accessed before initialization");
		}
		return instance;
	}

	/** Safe accessor for mixins, which may run before or after initialization. */
	public static CameraService cameraServiceOrNull() {
		return instance == null ? null : instance.cameraService;
	}

	/** Safe accessor for mixins. */
	public static HitMarkerFeature hitMarkerOrNull() {
		return instance == null ? null : instance.hitMarker;
	}

	/** Safe accessor for the jump mixin. */
	public static JumpCircleFeature jumpCircleOrNull() {
		return instance == null ? null : instance.jumpCircle;
	}

	/** Safe accessor for the mouse mixin that feeds the CPS counter. */
	public static KeystrokesFeature keystrokesOrNull() {
		return instance == null ? null : instance.keystrokes;
	}

	/** Safe accessor for the HUD layer. */
	public static TntTimerFeature tntTimerOrNull() {
		return instance == null ? null : instance.tntTimer;
	}

	/** Safe accessor for the HUD layer, the key drain and the menu's Clear row. */
	public static WaypointsFeature waypointsOrNull() {
		return instance == null ? null : instance.waypoints;
	}

	/** Safe accessor for mixins and HUD layers. */
	public static boolean isFeatureEnabled(String id) {
		return instance != null && instance.featureManager.isEnabled(id);
	}

	/** Safe accessor for mixins; {@code null} before the client initializes. */
	public static AuroraConfig configOrNull() {
		return instance == null ? null : instance.configManager.config();
	}

	public ConfigManager configManager() {
		return configManager;
	}

	public FeatureManager features() {
		return featureManager;
	}

	public CameraService cameraService() {
		return cameraService;
	}

	@Override
	public void onInitializeClient() {
		instance = this;

		configManager.load();

		featureManager.register(new CrosshairFeature());
		hitMarker = new HitMarkerFeature();
		featureManager.register(hitMarker);
		featureManager.register(new HudVisibilityFeature());

		ZoomFeature zoom = new ZoomFeature(cameraService);
		featureManager.register(zoom);
		featureManager.register(new NoBobFeature(cameraService));
		featureManager.register(new HurtCamFeature(cameraService));

		registerVisualFeatures();
		jumpCircle = new JumpCircleFeature();
		featureManager.register(jumpCircle);
		jumpCircle.install();
		ChinaHatFeature chinaHat = new ChinaHatFeature();
		featureManager.register(chinaHat);
		chinaHat.install();
		WingsFeature wings = new WingsFeature();
		featureManager.register(wings);
		wings.install();
		tntTimer = new TntTimerFeature();
		featureManager.register(tntTimer);
		tntTimer.install(featureManager);
		waypoints = new WaypointsFeature();
		featureManager.register(waypoints);
		waypoints.install(featureManager);
		featureManager.register(new HitColorFeature());
		targetHud = new TargetHudFeature();
		featureManager.register(targetHud);
		targetHud.install(featureManager);
		featureManager.register(new WatermarkFeature());
		featureManager.register(new EffectsHudFeature());
		featureManager.register(new ArmorHudFeature());
		featureManager.register(new StatsHudFeature());
		keystrokes = new KeystrokesFeature();
		featureManager.register(keystrokes);
		featureManager.register(new DeathCoordsFeature());

		HudManager.install(this);

		openConfigKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.aurora.open_config",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_RIGHT_SHIFT,
			KEY_CATEGORY
		));

		// Unbound on purpose: C belongs to OptiFine/Zoomify, Z to several zoom mods.
		zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.aurora.zoom",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_UNKNOWN,
			KEY_CATEGORY
		));
		zoom.setKey(zoomKey);

		// Also unbound: a world key that mutates persistent state is the highest
		// collision risk in the mod, and the vanilla Controls screen rebinds it.
		waypointKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.aurora.waypoint",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_UNKNOWN,
			KEY_CATEGORY
		));
		waypoints.setKey(waypointKey);

		ClientTickEvents.END_CLIENT_TICK.register(this::onEndClientTick);

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			cameraService.reset();

			if (tntTimer != null) {
				tntTimer.clearState();
			}
			if (waypoints != null) {
				waypoints.clearState();
			}
			if (targetHud != null) {
				targetHud.clearState();
			}
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> configManager.flush());

		Aurora.LOGGER.info("{} ready ({} feature(s), config at {})",
			Aurora.MOD_NAME,
			featureManager.all().size(),
			configManager.path()
		);
	}

	/**
	 * Registers the visual features whose behaviour lives in a mixin.
	 *
	 * <p>They are plain flags, but each one still gets a named entry so the
	 * config map, the menu and the mixin all refer to the same id.</p>
	 */
	private void registerVisualFeatures() {
		featureManager.register(new SimpleFeature(FeatureIds.TIME_CHANGER, FeatureCategory.WORLD, false));
		featureManager.register(new SimpleFeature(FeatureIds.CLEAR_WEATHER, FeatureCategory.WORLD, false));
		featureManager.register(new SimpleFeature(FeatureIds.SKY_TINT, FeatureCategory.ATMOSPHERE, false));
		featureManager.register(new SimpleFeature(FeatureIds.DAWN_FOG, FeatureCategory.ATMOSPHERE, false));
		featureManager.register(new SimpleFeature(FeatureIds.AURORA_BAND, FeatureCategory.ATMOSPHERE, false));
		featureManager.register(new SimpleFeature(FeatureIds.FULLBRIGHT, FeatureCategory.POST_PROCESSING, false));
		featureManager.register(new SimpleFeature(FeatureIds.FOG, FeatureCategory.ATMOSPHERE, false));
		featureManager.register(new SimpleFeature(FeatureIds.VIEW_MODEL, FeatureCategory.CAMERA, false));
		featureManager.register(new SimpleFeature(FeatureIds.HIDE_HAND, FeatureCategory.CAMERA, false));
		featureManager.register(new SimpleFeature(FeatureIds.BLOCK_OUTLINE, FeatureCategory.WORLD, false));
		featureManager.register(new SimpleFeature(FeatureIds.BLOCK_OVERLAY, FeatureCategory.WORLD, false));
		featureManager.register(new SimpleFeature(FeatureIds.ITEM_PHYSIC, FeatureCategory.WORLD, false));
		featureManager.register(new SimpleFeature(FeatureIds.HIGHLIGHTER, FeatureCategory.HUD, false));
		featureManager.register(new SimpleFeature(FeatureIds.SWING_ANIMATION, FeatureCategory.CAMERA, false));
		featureManager.register(new SimpleFeature(FeatureIds.ASPECT_RATIO, FeatureCategory.CAMERA, false));
		featureManager.register(new SimpleFeature(FeatureIds.PARTICLES, FeatureCategory.WORLD, false));
		featureManager.register(new SimpleFeature(FeatureIds.STREAMER_MODE, FeatureCategory.HUD, false));
		featureManager.register(new SimpleFeature(FeatureIds.REMOVE_FIRE, FeatureCategory.POST_PROCESSING, false));
		featureManager.register(new SimpleFeature(FeatureIds.REMOVE_WATER, FeatureCategory.POST_PROCESSING, false));
		featureManager.register(new SimpleFeature(FeatureIds.REMOVE_VIGNETTE, FeatureCategory.POST_PROCESSING, false));
		featureManager.register(new SimpleFeature(FeatureIds.REMOVE_PUMPKIN, FeatureCategory.POST_PROCESSING, false));
		featureManager.register(new SimpleFeature(FeatureIds.REMOVE_SCOREBOARD, FeatureCategory.HUD, false));
		featureManager.register(new SimpleFeature(FeatureIds.REMOVE_PORTAL, FeatureCategory.POST_PROCESSING, false));
		featureManager.register(new SimpleFeature(FeatureIds.HIDE_POTION_PARTICLES, FeatureCategory.POST_PROCESSING, false));
	}

	private void onEndClientTick(Minecraft client) {
		while (openConfigKey.consumeClick()) {
			if (configManager.reloadIfChanged()) {
				featureManager.applyConfig();
			}

			client.setScreen(new AuroraMenuScreen(client.screen));
		}

		while (waypointKey.consumeClick()) {
			waypoints.onKeyPressed(client);
		}

		configManager.tick();
		featureManager.tick(client);
	}
}
