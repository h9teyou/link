package dev.aurora.client.ui.menu;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the one rule the menu cannot express in code: every feature card has
 * a description in both shipped languages, and the two key sets stay equal.
 */
class MenuLanguageTest {
	private static Set<String> keys(String language) {
		String path = "/assets/aurora/lang/" + language + ".json";

		try (InputStream stream = MenuLanguageTest.class.getResourceAsStream(path)) {
			assertNotNull(stream, path);
			JsonObject object = JsonParser.parseReader(
				new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
			return object.keySet();
		} catch (Exception exception) {
			throw new AssertionError("Could not read " + path, exception);
		}
	}

	@Test
	void keySetsAreIdentical() {
		assertEquals(keys("en_us"), keys("ru_ru"));
	}

	@Test
	void everyFeatureHasADescription() {
		Set<String> english = keys("en_us");

		for (String key : english) {
			if (key.startsWith("feature.aurora.") && !key.endsWith(".desc")) {
				assertTrue(english.contains(key + ".desc"), "Missing description for " + key);
			}
		}
	}
}
