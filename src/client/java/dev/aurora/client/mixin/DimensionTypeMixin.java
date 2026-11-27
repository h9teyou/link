package dev.aurora.client.mixin;

import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureIds;
import net.minecraft.util.Mth;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Time changer.
 *
 * <p>Target: {@code DimensionType#timeOfDay(long)}.
 * Reason: every sky and light calculation goes through this method, so one
 * return value changes sunrise, sunset and the celestial angle consistently.
 * Fallback: without this injector the world keeps its server time.</p>
 *
 * <p>The formula mirrors the vanilla method; only the day time input is
 * replaced. The mixin is client-only, so the server never sees the change.</p>
 */
@Mixin(DimensionType.class)
public abstract class DimensionTypeMixin {
	@Inject(method = "timeOfDay", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$timeChanger(long dayTime, CallbackInfoReturnable<Float> cir) {
		if (!AuroraClient.isFeatureEnabled(FeatureIds.TIME_CHANGER)) {
			return;
		}

		AuroraConfig config = AuroraClient.configOrNull();

		if (config == null) {
			return;
		}

		int target = config.visuals.timePreset.resolve(config.visuals.customTime);
		double fraction = Mth.frac(target / 24000.0 - 0.25);
		double curve = 0.5 - Math.cos(fraction * Math.PI) / 2.0;
		cir.setReturnValue((float) (fraction * 2.0 + curve) / 3.0F);
	}
}
