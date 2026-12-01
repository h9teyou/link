package dev.aurora.client.render;

/**
 * Per-render-state ground flag for the item physics feature.
 *
 * <p>{@code ItemEntityRenderer#render} only receives the render state, not the
 * entity, so the "is the item resting on a block" bit has to travel with the
 * state. Implemented by a mixin; the renderer casts to this interface and never
 * allocates.</p>
 */
public interface ItemPhysicState {
	void aurora$setOnGround(boolean onGround);

	boolean aurora$isOnGround();
}
