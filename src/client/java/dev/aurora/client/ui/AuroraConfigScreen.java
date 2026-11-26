package dev.aurora.client.ui;

import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.hud.CrosshairFeature;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * First-pass settings screen.
 *
 * <p>It deliberately uses vanilla widgets only. YACL will replace the layout
 * once the feature set grows; the important part today is that every toggle is
 * wired to the same {@link dev.aurora.client.feature.FeatureManager} path that
 * a config file edit uses.</p>
 */
public final class AuroraConfigScreen extends Screen {
	private final Screen parent;
	private final AuroraClient client = AuroraClient.get();

	public AuroraConfigScreen(Screen parent) {
		super(Component.translatable("screen.aurora.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int centerX = this.width / 2;
		int top = this.height / 2 - 42;

		this.addRenderableWidget(Button.builder(crosshairLabel(), button -> {
			boolean enabled = !this.client.features().isEnabled(CrosshairFeature.ID);
			this.client.features().setEnabled(CrosshairFeature.ID, enabled);
			button.setMessage(crosshairLabel());
		}).bounds(centerX - 110, top, 220, 20).build());

		this.addRenderableWidget(Button.builder(styleLabel(), button -> {
			cycleCrosshairStyle();
			button.setMessage(styleLabel());
		}).bounds(centerX - 110, top + 26, 220, 20).build());

		this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.onClose())
			.bounds(centerX - 110, top + 64, 220, 20)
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
		this.client.configManager().save();

		if (this.minecraft != null) {
			this.minecraft.setScreen(this.parent);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private Component crosshairLabel() {
		boolean enabled = this.client.features().isEnabled(CrosshairFeature.ID);
		return Component.translatable("option.aurora.custom_crosshair")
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
		this.client.configManager().save();
	}
}
