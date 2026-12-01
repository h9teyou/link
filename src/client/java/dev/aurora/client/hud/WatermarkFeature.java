package dev.aurora.client.hud;

import dev.aurora.Aurora;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Small "Aurora" label in the top-left corner.
 *
 * <p>The label is built once when the config is bound, so the per-frame path is
 * a single string and a single draw call. The card fades and lifts into place
 * on the first frames, which is the shared HUD entrance from {@link HudStyle}.</p>
 */
public final class WatermarkFeature extends Feature implements HudModule {
	public static final String ID = "watermark";

	private static final int PAD = 4;

	private final HudStyle.Animation animation = new HudStyle.Animation();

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

	@Override
	protected void onDisable() {
		animation.reset();
	}

	@Override
	public AuroraConfig.HudPlacement placement() {
		return settings == null ? null : settings.layout.watermark;
	}

	@Override
	public int hudWidth(Font font) {
		return font.width(label) + PAD * 2;
	}

	@Override
	public int hudHeight(Font font) {
		return font.lineHeight + PAD + 1;
	}

	@Override
	public void renderAt(GuiGraphics graphics, Font font, int x, int y) {
		if (settings == null || Minecraft.getInstance().player == null) {
			return;
		}

		float appear = animation.next(1.0F, HudStyle.APPEAR_RATE);
		int width = hudWidth(font);
		int height = hudHeight(font);
		int drawY = y + Math.round((1.0F - appear) * 3.0F);

		HudStyle.panel(graphics, x, drawY, width, height, HudStyle.fade(HudStyle.PANEL, appear),
			HudStyle.fade(HudStyle.PANEL_EDGE, appear));
		graphics.drawString(font, label, x + PAD, drawY + (height - font.lineHeight) / 2,
			HudStyle.fade(settings.watermarkColor, appear), true);
	}
}
