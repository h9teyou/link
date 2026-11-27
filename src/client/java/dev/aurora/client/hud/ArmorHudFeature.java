package dev.aurora.client.hud;

import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Compact armour and durability readout.
 *
 * <p>The four equipment slots are sampled on the client tick and cached as
 * strings, so the render path is four draw calls and no allocation. Empty slots
 * are skipped rather than shown as blank rows.</p>
 */
public final class ArmorHudFeature extends Feature {
	public static final String ID = "armor_hud";

	private static final EquipmentSlot[] SLOTS = {
		EquipmentSlot.HEAD,
		EquipmentSlot.CHEST,
		EquipmentSlot.LEGS,
		EquipmentSlot.FEET
	};

	private final String[] lines = new String[SLOTS.length];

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
	}

	public void render(GuiGraphics graphics) {
		if (settings == null || count == 0) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		int y = AuroraClient.isFeatureEnabled(WatermarkFeature.ID) ? 2 + minecraft.font.lineHeight + 2 : 2;

		for (int index = 0; index < count; index++) {
			String line = lines[index];

			if (line == null) {
				continue;
			}

			graphics.drawString(minecraft.font, line, 2, y, settings.armorColor, true);
			y += minecraft.font.lineHeight + 1;
		}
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
