package dev.aurora.client.mixin;

import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureIds;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Particle density.
 *
 * <p>Target: {@code ParticleEngine#createParticle(...)}.
 * Reason: skipping a fraction of new particles is cheap, reversible and works
 * for every particle type without touching the particle registry.
 * Fallback: without this injector every particle is created.</p>
 */
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
	@Inject(method = "createParticle", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$particles(ParticleOptions options, double x, double y, double z, double velocityX,
			double velocityY, double velocityZ, CallbackInfoReturnable<Particle> cir) {
		if (!AuroraClient.isFeatureEnabled(FeatureIds.PARTICLES)) {
			return;
		}

		AuroraConfig config = AuroraClient.configOrNull();

		if (config == null) {
			return;
		}

		double multiplier = config.visuals.particleMultiplier;

		if (multiplier < 1.0D && ThreadLocalRandom.current().nextDouble() >= multiplier) {
			cir.setReturnValue(null);
		}
	}
}
