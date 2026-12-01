package dev.aurora.client.hud;

import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.util.Mth;

/**
 * Compact FPS, ping, position and facing readout in the bottom-right corner.
 *
 * <p>Every line is rebuilt on the client tick and only when its value changed,
 * so a still player draws four cached strings and allocates nothing. The block
 * sits bottom-right because vanilla leaves that corner empty: chat owns the
 * bottom-left, the hotbar the bottom-centre and the effect icons the top-right,
 * where {@link EffectsHudFeature} also draws.</p>
 */
public final class StatsHudFeature extends Feature implements HudModule {
	public static final String ID = "stats_hud";

	private static final String[] FACING = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
	private static final int STRIPE = 2;

	private final String[] lines = new String[4];
	private final HudStyle.Animation animation = new HudStyle.Animation();

	private AuroraConfig.HudModules settings;
	private int count;
	private int fpsCache = -1;
	private int pingCache = Integer.MIN_VALUE;
	private int coordX = Integer.MIN_VALUE;
	private int coordY = Integer.MIN_VALUE;
	private int coordZ = Integer.MIN_VALUE;
	private int facingCache = -1;
	private String fpsLine = "";
	private String pingLine = "";
	private String coordLine = "";
	private String facingLine = "";

	public StatsHudFeature() {
		super(ID, FeatureCategory.HUD, false);
	}

	@Override
	public void applyConfig(AuroraConfig config) {
		this.settings = config.hudModules;
	}

	@Override
	public void tick(Minecraft client) {
		count = 0;

		if (client.player == null) {
			return;
		}

		AuroraConfig.HudModules config = settings;

		if (config == null) {
			return;
		}

		if (config.statsShowFps) {
			int fps = client.getFps();

			if (fps != fpsCache) {
				fpsCache = fps;
				fpsLine = "FPS " + fps;
			}

			lines[count++] = fpsLine;
		}

		if (config.statsShowPing) {
			int ping = ping(client);

			if (ping != pingCache) {
				pingCache = ping;
				pingLine = ping < 0 ? "Ping —" : "Ping " + ping + " ms";
			}

			lines[count++] = pingLine;
		}

		if (config.statsShowCoords) {
			// Tenths as ints, so a moving player rebuilds only when the
			// displayed value actually changes.
			int x = Mth.floor(client.player.getX() * 10.0D + 0.5D);
			int y = Mth.floor(client.player.getY() * 10.0D + 0.5D);
			int z = Mth.floor(client.player.getZ() * 10.0D + 0.5D);

			if (x != coordX || y != coordY || z != coordZ) {
				coordX = x;
				coordY = y;
				coordZ = z;
				coordLine = "XYZ " + tenths(client.player.getX()) + " / " + tenths(client.player.getY())
					+ " / " + tenths(client.player.getZ());
			}

			lines[count++] = coordLine;
		}

		if (config.statsShowDirection) {
			int facing = Mth.floor(client.player.getYRot() * 8.0F / 360.0F + 0.5F) & 7;

			if (facing != facingCache) {
				facingCache = facing;
				facingLine = FACING[facing];
			}

			lines[count++] = facingLine;
		}
	}

	@Override
	protected void onDisable() {
		count = 0;
		animation.reset();
	}

	@Override
	public void renderAt(GuiGraphics graphics, Font font, int x, int y) {
		if (settings == null || count == 0) {
			return;
		}

		float appear = animation.next(1.0F, HudStyle.APPEAR_RATE);
		int width = hudWidth(font);
		int height = hudHeight(font);
		int drawY = y + Math.round((1.0F - appear) * 3.0F);

		HudStyle.panel(graphics, x, drawY, width, height, HudStyle.fade(HudStyle.PANEL, appear),
			HudStyle.fade(HudStyle.PANEL_EDGE, appear));
		graphics.fill(x + HudStyle.PAD_X, drawY + HudStyle.PAD_Y,
			x + HudStyle.PAD_X + STRIPE, drawY + height - HudStyle.PAD_Y,
			HudStyle.fade(HudStyle.ACCENT, appear));

		int lineHeight = font.lineHeight + 1;
		int lineY = drawY + HudStyle.PAD_Y;
		int textX = x + HudStyle.PAD_X + STRIPE + 3;
		int color = HudStyle.fade(settings.statsColor, appear);

		for (int index = 0; index < count; index++) {
			String line = lines[index];

			if (line != null) {
				graphics.drawString(font, line, textX, lineY, color, true);
			}

			lineY += lineHeight;
		}
	}

	@Override
	public AuroraConfig.HudPlacement placement() {
		return settings == null ? null : settings.layout.stats;
	}

	@Override
	public int hudWidth(Font font) {
		int widest = 0;

		for (int index = 0; index < count; index++) {
			String line = lines[index];

			if (line != null) {
				widest = Math.max(widest, font.width(line));
			}
		}

		return widest == 0 ? 0 : widest + HudStyle.PAD_X * 2 + STRIPE + 3;
	}

	@Override
	public int hudHeight(Font font) {
		return count == 0 ? 0 : count * (font.lineHeight + 1) - 1 + HudStyle.PAD_Y * 2;
	}

	/** Latency in milliseconds, or -1 when the player list has no entry yet. */
	private static int ping(Minecraft client) {
		ClientPacketListener connection = client.getConnection();

		if (connection == null || client.player == null) {
			return -1;
		}

		PlayerInfo info = connection.getPlayerInfo(client.player.getUUID());

		return info == null ? -1 : info.getLatency();
	}

	/** One decimal without the trailing ".0" for whole numbers. */
	private static String tenths(double value) {
		double rounded = Math.round(value * 10.0D) / 10.0D;

		if (rounded == Math.rint(rounded)) {
			return Long.toString((long) rounded);
		}

		return Double.toString(rounded);
	}
}
