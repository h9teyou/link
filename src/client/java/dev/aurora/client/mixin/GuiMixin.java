package dev.aurora.client.mixin;

import dev.aurora.client.AuroraClient;
import dev.aurora.client.feature.FeatureIds;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vignette removal.
 *
 * <p>Target: {@code Gui#renderVignette(GuiGraphics, Entity)}.
 * Reason: the vignette is a HUD overlay, not a world post effect, so it is
 * cancelled here without touching the world render path.
 * Fallback: without this injector the vanilla vignette is drawn.</p>
 */
@Mixin(Gui.class)
public abstract class GuiMixin {
	@Inject(method = "renderVignette", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$removeVignette(GuiGraphics graphics, Entity entity, CallbackInfo ci) {
		if (AuroraClient.isFeatureEnabled(FeatureIds.REMOVE_VIGNETTE)) {
			ci.cancel();
		}
	}
}
