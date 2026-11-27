package dev.aurora.client.hud;

import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Prints the player's coordinates into chat when they die.
 *
 * <p>This is a client-side note about information the player already owns; it
 * does not read the server's death message or send anything. The flag is reset
 * as soon as the player respawns, so one death produces one message.</p>
 */
public final class DeathCoordsFeature extends Feature {
	public static final String ID = "death_coords";

	private boolean dead;

	public DeathCoordsFeature() {
		super(ID, FeatureCategory.HUD, false);
	}

	@Override
	public void tick(Minecraft client) {
		if (client.player == null) {
			dead = false;
			return;
		}

		if (!client.player.isDeadOrDying()) {
			dead = false;
			return;
		}

		if (dead) {
			return;
		}

		dead = true;
		client.player.displayClientMessage(Component.translatable("message.aurora.death_coords",
			format(client.player.getX()),
			format(client.player.getY()),
			format(client.player.getZ())), false);
	}

	@Override
	protected void onDisable() {
		dead = false;
	}

	private static String format(double value) {
		return String.format(Locale.ROOT, "%.0f", value);
	}
}
