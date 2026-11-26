package dev.aurora.client.mixin;

import net.minecraft.client.gui.font.FontSet;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Read-only access to the font-set resolver.
 *
 * <p>Target: {@code Font#getFontSet(ResourceLocation)}, the same package-private
 * lookup {@code drawInBatch} uses to resolve a style's font.</p>
 *
 * <p>Reason: Minecraft has no public API for a {@code Font} bound to a custom
 * resource-pack font id. Aurora ships its own UI typeface, and this accessor is
 * the smallest hook that exposes it.</p>
 *
 * <p>Fallback: if the accessor is not applied, {@code MenuFont} catches the
 * linkage error once and uses the vanilla font, so the menu stays readable.</p>
 */
@Mixin(net.minecraft.client.gui.Font.class)
public interface FontAccessor {
	@Invoker("getFontSet")
	FontSet aurora$getFontSet(ResourceLocation id);
}
