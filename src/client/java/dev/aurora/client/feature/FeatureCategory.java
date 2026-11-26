package dev.aurora.client.feature;

/**
 * Broad buckets used by the settings screen and by the roadmap. Categories do
 * not affect rendering; they only keep a growing feature list navigable.
 */
public enum FeatureCategory {
	HUD("hud"),
	CAMERA("camera"),
	ATMOSPHERE("atmosphere"),
	POST_PROCESSING("post_processing"),
	WORLD("world");

	private final String id;

	FeatureCategory(String id) {
		this.id = id;
	}

	public String id() {
		return id;
	}

	public String translationKey() {
		return "category.aurora." + id;
	}
}
