package dev.aurora.client.hud;

import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.Locale;

/**
 * Active potion effects with a compact remaining time.
 *
 * <p>Effect names and times are rebuilt on the client tick, not per frame, so
 * drawing is a fixed-size loop over cached strings. The list is capped; a
 * player with more than sixteen visible effects does not need a full-screen
 * wall of text. The card and the accent stripe come from {@link HudStyle}.</p>
 */
public final class EffectsHudFeature extends Feature implements HudModule {
	public static final String ID = "effects_hud";

	private static final int MAX_EFFECTS = 16;
	private static final int STRIPE = 2;

	private final String[] lines = new String[MAX_EFFECTS];
	private final HudStyle.Animation animation = new HudStyle.Animation();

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
		animation.reset();
	}

	public void renderAt(GuiGraphics graphics, Font font, int x, int y) {
		if (settings == null || count == 0) {
			return;
		}

		float appear = animation.next(1.0F, HudStyle.APPEAR_RATE);
		int width = hudWidth(font);
		int height = hudHeight(font);
		int drawY = y + Math.round((1.0F - appear) * 3.0F);

		HudStyle.panel(graphics, x, drawY, width, height, HudStyle.fade(HudStyle.PANEL, appear),
			HudStyle.fade(HudStyle.PANEL_EDGE, appear));
		graphics.fill(x + HudStyle.PAD_X, drawY + HudStyle.PAD_Y,
			x + HudStyle.PAD_X + STRIPE, drawY + height - HudStyle.PAD_Y,
			HudStyle.fade(HudStyle.ACCENT, appear));

		int lineY = drawY + HudStyle.PAD_Y;
		int textX = x + HudStyle.PAD_X + STRIPE + 3;
		int color = HudStyle.fade(settings.effectsColor, appear);

		for (int index = 0; index < count; index++) {
			String line = lines[index];

			if (line == null) {
				continue;
			}

			graphics.drawString(font, line, textX, lineY, color, true);
			lineY += font.lineHeight + 1;
		}
	}

	@Override
	public AuroraConfig.HudPlacement placement() {
		return settings == null ? null : settings.layout.effects;
	}

	@Override
	public int hudWidth(Font font) {
		int widest = 0;

		for (int index = 0; index < count; index++) {
			String line = lines[index];

			if (line != null) {
				widest = Math.max(widest, font.width(line));
			}
		}

		return widest == 0 ? 0 : widest + HudStyle.PAD_X * 2 + STRIPE + 3;
	}

	@Override
	public int hudHeight(Font font) {
		return count == 0 ? 0 : count * (font.lineHeight + 1) - 1 + HudStyle.PAD_Y * 2;
	}

	private static String duration(MobEffectInstance effect) {
		if (effect.isInfiniteDuration()) {
			return "\u221e";
		}

		int seconds = effect.getDuration() / 20;
		return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
	}
}
