package dev.aurora.client.mixin;

import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Read-only access to the overlay texture's pixels.
 *
 * <p>Target: the private {@code OverlayTexture#texture} field.</p>
 *
 * <p>Reason: the hurt half of this 16×16 dynamic texture is the only place the
 * damage flash colour comes from. Repainting it is client-side and invisible to
 * the server. {@code HitColorFeature} owns the pixel loop; this accessor is the
 * only hook.</p>
 *
 * <p>Fallback: if the accessor is not applied the cast fails, the feature logs
 * once and disables itself, and vanilla red remains.</p>
 */
@Mixin(OverlayTexture.class)
public interface OverlayTextureAccess {
	@Accessor("texture")
	DynamicTexture aurora$texture();
}
