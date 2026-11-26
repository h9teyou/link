package dev.aurora.client.feature;

import dev.aurora.Aurora;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.config.ConfigManager;
import net.minecraft.client.Minecraft;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Registry and state owner for all features.
 *
 * <p>The config map is the source of truth for the enabled state. Registering a
 * feature whose id is absent from the map stores its default, which makes new
 * features opt-in or opt-out without a config migration.</p>
 *
 * <p>Every call into a feature is isolated: a feature that throws is disabled
 * once, logged once, and skipped for the rest of the session. That keeps a
 * broken effect from taking the game down with it.</p>
 */
public final class FeatureManager {
	private final ConfigManager configManager;
	private final Map<String, Feature> features = new LinkedHashMap<>();
	private final Set<String> failed = new HashSet<>();

	private Feature[] tickOrder = new Feature[0];

	public FeatureManager(ConfigManager configManager) {
		this.configManager = configManager;
	}

	public void register(Feature feature) {
		if (features.putIfAbsent(feature.id(), feature) != null) {
			throw new IllegalArgumentException("Duplicate feature id: " + feature.id());
		}

		feature.applyConfig(configManager.config());

		Map<String, Boolean> states = configManager.config().features;
		boolean enabled = states.computeIfAbsent(feature.id(), ignored -> feature.defaultEnabled());

		guarded(feature, () -> feature.setEnabled(enabled));
		rebuildTickOrder();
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

		guarded(feature, () -> feature.setEnabled(enabled));
		configManager.config().features.put(id, enabled);
		configManager.saveDebounced();
	}

	public Collection<Feature> all() {
		return Collections.unmodifiableCollection(features.values());
	}

	/** Re-binds every feature after the config was replaced by a reload. */
	public void applyConfig() {
		for (Feature feature : features.values()) {
			try {
				feature.applyConfig(configManager.config());
			} catch (Throwable throwable) {
				Aurora.LOGGER.error("Feature {} could not read the new config", feature.id(), throwable);
			}
		}
	}

	/**
	 * Restores every feature to its declared default and re-seeds the
	 * {@code features} map. Run after {@code ConfigManager#resetToDefaults()},
	 * because that method replaces the whole config tree.
	 */
	public void resetToDefaults() {
		AuroraConfig config = configManager.config();
		config.features.clear();
		failed.clear();

		for (Feature feature : features.values()) {
			boolean enabled = feature.defaultEnabled();
			config.features.put(feature.id(), enabled);

			try {
				feature.applyConfig(config);
			} catch (Throwable throwable) {
				Aurora.LOGGER.error("Feature {} could not read the default config", feature.id(), throwable);
			}

			if (feature.isEnabled() != enabled) {
				guarded(feature, () -> feature.setEnabled(enabled));
			}
		}

		configManager.save();
	}

	public void tick(Minecraft client) {
		for (Feature feature : tickOrder) {
			if (feature.isEnabled()) {
				guarded(feature, () -> feature.tick(client));
			}
		}
	}

	private void guarded(Feature feature, Runnable action) {
		if (failed.contains(feature.id())) {
			return;
		}

		try {
			action.run();
		} catch (Throwable throwable) {
			failed.add(feature.id());
			Aurora.LOGGER.error("Feature {} failed and is disabled for this session", feature.id(), throwable);

			try {
				feature.setEnabled(false);
			} catch (Throwable ignored) {
				// The feature is already broken; a failing disable must not escape.
			}
		}
	}

	private void rebuildTickOrder() {
		tickOrder = features.values().toArray(new Feature[0]);
	}
}
