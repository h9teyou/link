package dev.aurora.client.mixin;

import dev.aurora.client.AuroraClient;
import dev.aurora.client.feature.FeatureIds;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Clear weather.
 *
 * <p>Target: {@code Level#getRainLevel(float)} at the head.
 * Reason: every weather read on the client funnels through this one method —
 * {@code getThunderLevel} multiplies by it, {@code isRaining} and
 * {@code isThundering} test it, and the sky, cloud and fog colours darken with
 * it — so returning zero removes the rain, the thunder, the darkened sky and the
 * rain particles in one place. Fallback: without this injector the weather is
 * vanilla.</p>
 *
 * <p>The {@link ClientLevel} guard matters: this mixin is compiled against the
 * common {@code Level} class, which the integrated server also instantiates, and
 * a client mixin must never change what the server simulates. Injecting into
 * {@code ClientLevel} itself is not an option, because the method is inherited
 * from {@code Level} and has no override there.</p>
 */
@Mixin(Level.class)
public abstract class ClearWeatherMixin {
	@Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$clearWeather(float partialTick, CallbackInfoReturnable<Float> cir) {
		if (!((Object) this instanceof ClientLevel)) {
			return;
		}

		if (AuroraClient.isFeatureEnabled(FeatureIds.CLEAR_WEATHER)) {
			cir.setReturnValue(0.0F);
		}
	}
}
