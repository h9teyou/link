package dev.aurora.client.mixin;

import dev.aurora.client.render.ItemPhysicState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Carries the item's ground flag from the entity to the render state.
 *
 * <p>Target: {@code ItemEntityRenderState}, one extra boolean field.
 * Reason: 1.21.8 extracts a render state and renders it later, so the renderer
 * no longer sees the entity and cannot ask whether the item is resting.
 * Fallback: without this field the outline renderer treats every item as
 * airborne and leaves vanilla behaviour alone.</p>
 */
@Mixin(ItemEntityRenderState.class)
public class ItemEntityRenderStateMixin implements ItemPhysicState {
	@Unique
	private boolean aurora$onGround;

	@Override
	public void aurora$setOnGround(boolean onGround) {
		this.aurora$onGround = onGround;
	}

	@Override
	public boolean aurora$isOnGround() {
		return this.aurora$onGround;
	}
}
