package dev.aurora;

import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared, loader-safe constants for Aurora.
 *
 * <p>Aurora is a client-only mod, but keeping the id, name and logger in the
 * common source set makes them available to every client class and to future
 * tooling without duplicating string literals.</p>
 */
public final class Aurora {
	public static final String MOD_ID = "aurora";
	public static final String MOD_NAME = "Aurora";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

	private Aurora() {
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
