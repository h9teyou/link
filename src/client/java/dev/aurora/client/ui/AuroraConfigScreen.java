package dev.aurora.client.ui;

import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Interim settings screen built from vanilla widgets.
 *
 * <p>It exists so every feature is reachable while the YACL screen is being
 * written, and it stays as the fallback for a jar without YACL. The important
 * part is that it goes through the same {@link FeatureManager} path a config
 * file edit uses, so the two cannot disagree.</p>
 */
public final class AuroraConfigScreen extends Screen {
	private static final int ROW_WIDTH = 220;
	private static final int ROW_HEIGHT = 20;
	private static final int ROW_SPACING = 24;

	private final Screen parent;
	private final AuroraClient client = AuroraClient.get();

	public AuroraConfigScreen(Screen parent) {
		super(Component.translatable("screen.aurora.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int centerX = this.width / 2;
		int rowCount = this.client.features().all().size();
		int top = this.height / 2 - (rowCount * ROW_SPACING + 2 * ROW_SPACING) / 2;

		int row = 0;
		for (Feature feature : this.client.features().all()) {
			String id = feature.id();
			this.addRenderableWidget(Button.builder(featureLabel(feature), button -> {
				FeatureManager features = this.client.features();
				features.setEnabled(id, !features.isEnabled(id));
				button.setMessage(featureLabel(feature));
			}).bounds(centerX - ROW_WIDTH / 2, top + row * ROW_SPACING, ROW_WIDTH, ROW_HEIGHT).build());
			row++;
		}

		this.addRenderableWidget(Button.builder(styleLabel(), button -> {
			cycleCrosshairStyle();
			button.setMessage(styleLabel());
		}).bounds(centerX - ROW_WIDTH / 2, top + row * ROW_SPACING, ROW_WIDTH, ROW_HEIGHT).build());

		row++;
		this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.onClose())
			.bounds(centerX - ROW_WIDTH / 2, top + row * ROW_SPACING, ROW_WIDTH, ROW_HEIGHT)
			.build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 22, 0xFFFFFFFF);
		graphics.drawCenteredString(this.font, Component.translatable("screen.aurora.subtitle"),
			this.width / 2, 38, 0xFF8A8A8A);
	}

	@Override
	public void onClose() {
		this.client.configManager().flush();

		if (this.minecraft != null) {
			this.minecraft.setScreen(this.parent);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private Component featureLabel(Feature feature) {
		boolean enabled = this.client.features().isEnabled(feature.id());
		return Component.translatable(feature.displayNameKey())
			.append(": ")
			.append(Component.translatable(enabled ? "option.aurora.on" : "option.aurora.off"));
	}

	private Component styleLabel() {
		AuroraConfig.CrosshairStyle style = this.client.configManager().config().hud.crosshairStyle;
		String key = "crosshair.aurora." + style.name().toLowerCase(Locale.ROOT);
		return Component.translatable("option.aurora.crosshair_style")
			.append(": ")
			.append(Component.translatable(key));
	}

	private void cycleCrosshairStyle() {
		AuroraConfig config = this.client.configManager().config();
		AuroraConfig.CrosshairStyle[] values = AuroraConfig.CrosshairStyle.values();
		config.hud.crosshairStyle = values[(config.hud.crosshairStyle.ordinal() + 1) % values.length];
		this.client.configManager().saveDebounced();
	}
}
