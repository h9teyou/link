package dev.aurora.client.mixin;

import dev.aurora.client.AuroraClient;
import dev.aurora.client.hud.HitMarkerFeature;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hit-marker trigger.
 *
 * <p>Vanilla only reaches {@code attack} when the crosshair is actually on an
 * entity, so a miss never fires the marker. {@code require = 0} keeps the mod
 * alive if the signature moves.</p>
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
	/**
	 * Target: {@code MultiPlayerGameMode#attack(Player, Entity)}.
	 * Reason: the earliest point where a real hit is known.
	 * Fallback: without this injector the hit marker never appears.
	 */
	@Inject(method = "attack", at = @At("HEAD"), require = 0)
	private void aurora$hitMarker(Player player, Entity target, CallbackInfo callback) {
		HitMarkerFeature feature = AuroraClient.hitMarkerOrNull();

		if (feature != null && feature.isEnabled()) {
			feature.onHit();
		}
	}
}
