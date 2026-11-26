package dev.aurora.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.aurora.Aurora;
import dev.aurora.client.config.ConfigManager;
import dev.aurora.client.feature.FeatureManager;
import dev.aurora.client.hud.CrosshairFeature;
import dev.aurora.client.hud.HudManager;
import dev.aurora.client.ui.AuroraConfigScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * Client entrypoint. Everything in Aurora is deliberately client-side: the mod
 * never needs to be installed on a server and must not change gameplay state.
 */
public final class AuroraClient implements ClientModInitializer {
	public static final String KEY_CATEGORY = "key.category.aurora";

	private static AuroraClient instance;

	private final ConfigManager configManager = new ConfigManager();
	private final FeatureManager featureManager = new FeatureManager(configManager);

	private KeyMapping openConfigKey;

	public static AuroraClient get() {
		if (instance == null) {
			throw new IllegalStateException("AuroraClient accessed before initialization");
		}
		return instance;
	}

	public ConfigManager configManager() {
		return configManager;
	}

	public FeatureManager features() {
		return featureManager;
	}

	@Override
	public void onInitializeClient() {
		instance = this;

		configManager.load();
		featureManager.register(new CrosshairFeature(configManager.config().hud));
		HudManager.install(this);

		openConfigKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.aurora.open_config",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_RIGHT_SHIFT,
			KEY_CATEGORY
		));

		ClientTickEvents.END_CLIENT_TICK.register(this::onEndClientTick);

		Aurora.LOGGER.info("Aurora {} ready ({} feature(s), config at {})",
			Aurora.MOD_NAME,
			featureManager.all().size(),
			configManager.path()
		);
	}

	private void onEndClientTick(Minecraft client) {
		while (openConfigKey.consumeClick()) {
			client.setScreen(new AuroraConfigScreen(client.screen));
		}

		featureManager.tick(client);
	}
}
