package dev.aurora.client.mixin;

import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureIds;
import dev.aurora.client.render.ItemHighlighter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Inventory highlighter.
 *
 * <p>Target: {@code AbstractContainerScreen#renderSlot(GuiGraphics, Slot)} at
 * the head. Reason: every container screen funnels its item drawing through
 * this method, and it runs after {@code renderBg} and before the icon, so a
 * fill at {@code slot.x/slot.y} lands exactly behind the item. Doing it in
 * {@code renderBg} would need one override per screen and would miss modded
 * containers. Fallback: without this injector slots stay vanilla.</p>
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
	@Inject(method = "renderSlot", at = @At("HEAD"), require = 0)
	private void aurora$highlightSlot(GuiGraphics graphics, Slot slot, CallbackInfo ci) {
		if (!AuroraClient.isFeatureEnabled(FeatureIds.HIGHLIGHTER)) {
			return;
		}

		AuroraConfig config = AuroraClient.configOrNull();

		if (config == null) {
			return;
		}

		ItemHighlighter.render(graphics, slot.getItem(), slot.x, slot.y, config.highlighter);
	}
}
