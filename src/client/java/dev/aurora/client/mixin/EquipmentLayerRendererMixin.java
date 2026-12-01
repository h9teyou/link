package dev.aurora.client.mixin;

import dev.aurora.client.render.ArmorTint;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Applies the hit colour to armour layer colours.
 *
 * <p>Target: {@code EquipmentLayerRenderer#getColorForLayer(EquipmentClientInfo.Layer,
 * int)} at the return.</p>
 *
 * <p>Reason: this static helper is the single place a dyed or undyed layer's
 * colour is decided. Multiplying it here tints armour with the body without
 * touching any render type or texture. {@link ArmorTint} only reports active
 * while a hurt entity is being rendered, so other entities keep their colours.</p>
 *
 * <p>Fallback: without this injector armour keeps its vanilla colour.</p>
 */
@Mixin(EquipmentLayerRenderer.class)
public abstract class EquipmentLayerRendererMixin {
	@Inject(method = "getColorForLayer", at = @At("RETURN"), cancellable = true, require = 0)
	private static void aurora$tintArmor(EquipmentClientInfo.Layer layer, int color,
			CallbackInfoReturnable<Integer> callback) {
		int tinted = ArmorTint.apply(callback.getReturnValueI());

		if (tinted != callback.getReturnValueI()) {
			callback.setReturnValue(tinted);
		}
	}
}
