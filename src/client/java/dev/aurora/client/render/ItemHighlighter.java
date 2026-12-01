package dev.aurora.client.render;

import dev.aurora.client.config.AuroraConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ShulkerBoxBlock;

/**
 * Paints a category tint behind items in container slots.
 *
 * <p>The tint is submitted at the head of {@code renderSlot}, which runs after
 * the screen background and before the item, so it can never cover the icon or
 * the stack count. Categories are resolved from the stack itself, never from
 * the slot index: the same code then works in the inventory, a chest, a
 * shulker box and the creative tab.</p>
 *
 * <p>Colours are RGB; the alpha always comes from the user's opacity slider, so
 * one category cannot become opaque by picking an opaque swatch. Drawing costs
 * between one and five fills per non-empty slot and allocates nothing.</p>
 */
public final class ItemHighlighter {
	private static final int SLOT_SIZE = 16;

	private ItemHighlighter() {
	}

	/** Draws the tint for one slot. Must run before the item itself. */
	public static void render(GuiGraphics graphics, ItemStack stack, int x, int y,
			AuroraConfig.Highlighter settings) {
		if (settings == null || stack.isEmpty()) {
			return;
		}

		Category category = categoryOf(stack);

		if (category == null || settings.style == null) {
			return;
		}

		int alpha = Math.round(255.0F * settings.opacity);

		if (alpha <= 0) {
			return;
		}

		int rgb = colorOf(category, settings);

		switch (settings.style) {
			case FILL -> graphics.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, (alpha << 24) | rgb);
			case GLOW -> {
				// A soft wash plus a bright one-pixel rim: the eye reads it as a
				// lit slot rather than a flat sticker, and it costs four extra
				// strips that never overlap the icon.
				graphics.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE,
					(Math.round(alpha * 0.5F) << 24) | rgb);
				int rim = (alpha << 24) | rgb;
				graphics.fill(x, y, x + SLOT_SIZE, y + 1, rim);
				graphics.fill(x, y + SLOT_SIZE - 1, x + SLOT_SIZE, y + SLOT_SIZE, rim);
				graphics.fill(x, y + 1, x + 1, y + SLOT_SIZE - 1, rim);
				graphics.fill(x + SLOT_SIZE - 1, y + 1, x + SLOT_SIZE, y + SLOT_SIZE - 1, rim);
			}
			case GRADIENT -> {
				int shade = settings.gradientColor & 0xFFFFFF;
				graphics.fillGradient(x, y, x + SLOT_SIZE, y + SLOT_SIZE,
					(alpha << 24) | rgb, (Math.round(alpha * 0.55F) << 24) | shade);
			}
		}
	}

	/**
	 * Category in priority order. Specific item types win over the generic
	 * "enchanted" bucket, so an enchanted golden apple stays gold.
	 */
	public static Category categoryOf(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}

		if (stack.is(Items.ELYTRA)) {
			return Category.ELYTRA;
		}
		if (stack.is(Items.TOTEM_OF_UNDYING)) {
			return Category.TOTEM;
		}
		if (stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) {
			return Category.POTION;
		}
		if (stack.is(Items.GOLDEN_APPLE) || stack.is(Items.ENCHANTED_GOLDEN_APPLE)) {
			return Category.GOLDEN_APPLE;
		}
		if (stack.is(Items.ENDER_PEARL) || stack.is(Items.ENDER_EYE)) {
			return Category.ENDER_PEARL;
		}
		if (stack.getItem() instanceof BlockItem blockItem
			&& blockItem.getBlock() instanceof ShulkerBoxBlock) {
			return Category.SHULKER;
		}
		if (stack.is(Items.FIREWORK_ROCKET) || stack.is(Items.FIREWORK_STAR)) {
			return Category.FIREWORK;
		}
		if (stack.isEnchanted() || stack.is(Items.ENCHANTED_BOOK)) {
			return Category.ENCHANTED;
		}

		return null;
	}

	private static int colorOf(Category category, AuroraConfig.Highlighter settings) {
		int color = switch (category) {
			case ELYTRA -> settings.elytraColor;
			case TOTEM -> settings.totemColor;
			case POTION -> settings.potionColor;
			case GOLDEN_APPLE -> settings.goldenAppleColor;
			case ENDER_PEARL -> settings.enderPearlColor;
			case SHULKER -> settings.shulkerColor;
			case FIREWORK -> settings.fireworkColor;
			case ENCHANTED -> settings.enchantedColor;
		};

		return color & 0xFFFFFF;
	}

	/** Categories are ordered by how specific they are; see {@link #categoryOf}. */
	public enum Category {
		ELYTRA,
		TOTEM,
		POTION,
		GOLDEN_APPLE,
		ENDER_PEARL,
		SHULKER,
		FIREWORK,
		ENCHANTED
	}
}
