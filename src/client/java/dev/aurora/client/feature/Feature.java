package dev.aurora.client.feature;

import dev.aurora.client.config.AuroraConfig;
import net.minecraft.client.Minecraft;

/**
 * A single toggleable visual feature.
 *
 * <p>Lifecycle hooks are called exactly once per state transition by
 * {@link FeatureManager}. Features must not assume that {@link #onEnable()} is
 * called on the render thread, but they may assume it is called on the client
 * thread.</p>
 */
public abstract class Feature {
	private final String id;
	private final FeatureCategory category;
	private final boolean defaultEnabled;
	private boolean enabled;

	protected Feature(String id, FeatureCategory category, boolean defaultEnabled) {
		this.id = id;
		this.category = category;
		this.defaultEnabled = defaultEnabled;
	}

	public final String id() {
		return id;
	}

	public final FeatureCategory category() {
		return category;
	}

	public final boolean defaultEnabled() {
		return defaultEnabled;
	}

	public final boolean isEnabled() {
		return enabled;
	}

	public final void setEnabled(boolean value) {
		if (enabled == value) {
			return;
		}

		enabled = value;

		if (value) {
			onEnable();
		} else {
			onDisable();
		}
	}

	public String displayNameKey() {
		return "feature.aurora." + id;
	}

	/**
	 * Re-binds the feature to the current config tree. Called on registration and
	 * after a reload, because a reload replaces the whole {@link AuroraConfig}
	 * instance.
	 */
	public void applyConfig(AuroraConfig config) {
	}

	protected void onEnable() {
	}

	protected void onDisable() {
	}

	public void tick(Minecraft client) {
	}
}
