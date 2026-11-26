package dev.aurora.client.feature;

import dev.aurora.client.config.ConfigManager;
import net.minecraft.client.Minecraft;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registry and state owner for all features.
 *
 * <p>The config map is the source of truth for the enabled state. Registering a
 * feature whose id is absent from the map stores its default, which makes new
 * features opt-in or opt-out without a config migration.</p>
 */
public final class FeatureManager {
	private final ConfigManager configManager;
	private final Map<String, Feature> features = new LinkedHashMap<>();

	public FeatureManager(ConfigManager configManager) {
		this.configManager = configManager;
	}

	public void register(Feature feature) {
		if (features.putIfAbsent(feature.id(), feature) != null) {
			throw new IllegalArgumentException("Duplicate feature id: " + feature.id());
		}

		Map<String, Boolean> states = configManager.config().features;
		boolean enabled = states.computeIfAbsent(feature.id(), ignored -> feature.defaultEnabled());
		feature.setEnabled(enabled);
	}

	public <T extends Feature> T get(String id, Class<T> type) {
		Feature feature = features.get(id);

		if (feature == null) {
			throw new IllegalStateException("Unknown feature: " + id);
		}

		return type.cast(feature);
	}

	public boolean isEnabled(String id) {
		Feature feature = features.get(id);
		return feature != null && feature.isEnabled();
	}

	public void setEnabled(String id, boolean enabled) {
		Feature feature = features.get(id);

		if (feature == null) {
			throw new IllegalArgumentException("Unknown feature: " + id);
		}

		if (feature.isEnabled() == enabled) {
			return;
		}

		feature.setEnabled(enabled);
		configManager.config().features.put(id, enabled);
		configManager.save();
	}

	public Collection<Feature> all() {
		return Collections.unmodifiableCollection(features.values());
	}

	public void tick(Minecraft client) {
		for (Feature feature : features.values()) {
			if (feature.isEnabled()) {
				feature.tick(client);
			}
		}
	}
}
