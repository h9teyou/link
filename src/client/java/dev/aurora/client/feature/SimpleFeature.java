package dev.aurora.client.feature;

/**
 * A feature whose whole behaviour lives in a mixin or a registry hook.
 *
 * <p>Removals, streamer mode and the world tweaks need no per-feature state:
 * the mixin asks {@code AuroraClient} whether the id is enabled and reads its
 * parameters from the config. Giving each one a named class keeps the registry
 * readable and the config map honest.</p>
 */
public final class SimpleFeature extends Feature {
	public SimpleFeature(String id, FeatureCategory category, boolean defaultEnabled) {
		super(id, category, defaultEnabled);
	}
}
