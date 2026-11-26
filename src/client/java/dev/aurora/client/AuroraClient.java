package dev.aurora.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.aurora.Aurora;
import dev.aurora.client.camera.CameraService;
import dev.aurora.client.camera.HurtCamFeature;
import dev.aurora.client.camera.NoBobFeature;
import dev.aurora.client.camera.ZoomFeature;
import dev.aurora.client.config.ConfigManager;
import dev.aurora.client.feature.FeatureManager;
import dev.aurora.client.hud.CrosshairFeature;
import dev.aurora.client.hud.HitMarkerFeature;
import dev.aurora.client.hud.HudManager;
import dev.aurora.client.hud.HudVisibilityFeature;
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
	private KeyMapping openConfigKey;
	private KeyMapping zoomKey;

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

		ClientTickEvents.END_CLIENT_TICK.register(this::onEndClientTick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> cameraService.reset());
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> configManager.flush());

		Aurora.LOGGER.info("{} ready ({} feature(s), config at {})",
			Aurora.MOD_NAME,
			featureManager.all().size(),
			configManager.path()
		);
	}

	private void onEndClientTick(Minecraft client) {
		while (openConfigKey.consumeClick()) {
			if (configManager.reloadIfChanged()) {
				featureManager.applyConfig();
			}

			client.setScreen(new AuroraMenuScreen(client.screen));
		}

		configManager.tick();
		featureManager.tick(client);
	}
}
