package dev.aurora.client.hud;

import dev.aurora.Aurora;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Small "Aurora" label in the top-left corner.
 *
 * <p>The label is built once when the config is bound, so the per-frame path is
 * a single string and a single draw call.</p>
 */
public final class WatermarkFeature extends Feature {
	public static final String ID = "watermark";

	private AuroraConfig.HudModules settings;
	private String label = Aurora.MOD_NAME;

	public WatermarkFeature() {
		super(ID, FeatureCategory.HUD, false);
	}

	@Override
	public void applyConfig(AuroraConfig config) {
		this.settings = config.hudModules;
		String version = FabricLoader.getInstance()
			.getModContainer(Aurora.MOD_ID)
			.map(container -> container.getMetadata().getVersion().getFriendlyString())
			.orElse("dev");
		this.label = settings.watermarkShowVersion ? Aurora.MOD_NAME + " " + version : Aurora.MOD_NAME;
	}

	public void render(GuiGraphics graphics) {
		if (settings == null) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();

		if (minecraft.player == null) {
			return;
		}

		graphics.drawString(minecraft.font, label, 2, 2, settings.watermarkColor, true);
	}
}
