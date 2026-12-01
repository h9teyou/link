package dev.aurora.client.mixin;

import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureIds;
import dev.aurora.client.render.JumpCircleFeature;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Swing duration and jump detection for the local player.
 *
 * <p>Swing: target {@code LivingEntity#getCurrentSwingDuration()}, at the
 * return. Reason: the whole swing timing — the arm animation and the item's own
 * {@code attackAnim} — is derived from this one number, so scaling it here
 * changes the speed everywhere at once without touching the attack cooldown or
 * anything the server can observe. The local-player check keeps other entities
 * on their vanilla animation. Fallback: without this injector every swing keeps
 * its vanilla duration.</p>
 *
 * <p>Jump: target {@code LivingEntity#jumpFromGround()} at the tail. Reason:
 * this is the exact frame the jump starts, before the player has moved, so the
 * cosmetic ring is anchored at the take-off position. Only the local player
 * feeds the ring; other entities are ignored. Fallback: without this injector
 * no ring is drawn.</p>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@Inject(method = "getCurrentSwingDuration", at = @At("RETURN"), cancellable = true, require = 0)
	private void aurora$swingSpeed(CallbackInfoReturnable<Integer> cir) {
		if (!AuroraClient.isFeatureEnabled(FeatureIds.SWING_ANIMATION)) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();

		if ((Object) this != minecraft.player) {
			return;
		}

		AuroraConfig config = AuroraClient.configOrNull();

		if (config == null) {
			return;
		}

		float speed = config.visuals.swingSpeed;

		if (Math.abs(speed - 1.0F) < 0.01F) {
			return;
		}

		cir.setReturnValue(Math.max(3, Math.round(cir.getReturnValueI() / speed)));
	}

	@Inject(method = "jumpFromGround", at = @At("TAIL"), require = 0)
	private void aurora$jumpCircle(CallbackInfo ci) {
		JumpCircleFeature jumpCircle = AuroraClient.jumpCircleOrNull();

		if (jumpCircle == null || !jumpCircle.isEnabled()) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();

		if ((Object) this == minecraft.player && minecraft.player != null) {
			jumpCircle.onJump(minecraft.player);
		}
	}
}
