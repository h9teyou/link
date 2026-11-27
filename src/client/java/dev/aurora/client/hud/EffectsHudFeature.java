package dev.aurora.client.hud;

import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.Locale;

/**
 * Active potion effects with a compact remaining time.
 *
 * <p>Effect names and times are rebuilt on the client tick, not per frame, so
 * drawing is a fixed-size loop over cached strings. The list is capped; a
 * player with more than sixteen visible effects does not need a full-screen
 * wall of text.</p>
 */
public final class EffectsHudFeature extends Feature {
	public static final String ID = "effects_hud";

	private static final int MAX_EFFECTS = 16;

	private final String[] lines = new String[MAX_EFFECTS];

	private AuroraConfig.HudModules settings;
	private int count;

	public EffectsHudFeature() {
		super(ID, FeatureCategory.HUD, false);
	}

	@Override
	public void applyConfig(AuroraConfig config) {
		this.settings = config.hudModules;
	}

	@Override
	public void tick(Minecraft client) {
		count = 0;

		if (client.player == null) {
			return;
		}

		for (MobEffectInstance effect : client.player.getActiveEffects()) {
			if (count >= MAX_EFFECTS) {
				break;
			}

			if (!effect.isVisible()) {
				continue;
			}

			String name = effect.getEffect().value().getDisplayName().getString();
			lines[count] = settings.effectsShowDuration ? name + "  " + duration(effect) : name;
			count++;
		}
	}

	@Override
	protected void onDisable() {
		count = 0;
	}

	public void render(GuiGraphics graphics, int width) {
		if (settings == null || count == 0) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		int y = 2;

		for (int index = 0; index < count; index++) {
			String line = lines[index];

			if (line == null) {
				continue;
			}

			graphics.drawString(minecraft.font, line, width - 2 - minecraft.font.width(line), y,
				settings.effectsColor, true);
			y += minecraft.font.lineHeight + 1;
		}
	}

	private static String duration(MobEffectInstance effect) {
		if (effect.isInfiniteDuration()) {
			return "\u221e";
		}

		int seconds = effect.getDuration() / 20;
		return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
	}
}
