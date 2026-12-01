package dev.aurora.client.hud;

import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Compact armour and durability readout.
 *
 * <p>The four equipment slots are sampled on the client tick and cached as
 * strings, so the render path is four draw calls and no allocation. Empty slots
 * are skipped rather than shown as blank rows. The card entrance is shared with
 * the rest of the HUD through {@link HudStyle}.</p>
 */
public final class ArmorHudFeature extends Feature implements HudModule {
	public static final String ID = "armor_hud";

	private static final EquipmentSlot[] SLOTS = {
		EquipmentSlot.HEAD,
		EquipmentSlot.CHEST,
		EquipmentSlot.LEGS,
		EquipmentSlot.FEET
	};

	private static final int STRIPE = 2;

	private final String[] lines = new String[SLOTS.length];
	private final HudStyle.Animation animation = new HudStyle.Animation();

	private AuroraConfig.HudModules settings;
	private int count;

	public ArmorHudFeature() {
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

		for (EquipmentSlot slot : SLOTS) {
			ItemStack stack = client.player.getItemBySlot(slot);

			if (stack.isEmpty()) {
				continue;
			}

			String name = stack.getHoverName().getString();
			lines[count] = durability(stack, name);
			count++;
		}
	}

	@Override
	protected void onDisable() {
		count = 0;
		animation.reset();
	}

	@Override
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
		int color = HudStyle.fade(settings.armorColor, appear);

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
		return settings == null ? null : settings.layout.armor;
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

	private String durability(ItemStack stack, String name) {
		if (!stack.isDamageableItem() || stack.getMaxDamage() <= 0) {
			return name;
		}

		int remaining = stack.getMaxDamage() - stack.getDamageValue();

		if (settings.armorShowPercentage) {
			int percent = Math.max(0, Math.min(100, Math.round(remaining * 100.0F / stack.getMaxDamage())));
			return name + "  " + percent + "%";
		}

		return name + "  " + remaining + "/" + stack.getMaxDamage();
	}
}
