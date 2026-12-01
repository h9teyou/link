package dev.aurora.client.hud;

import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.Feature;
import dev.aurora.client.feature.FeatureCategory;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

/**
 * WASD, mouse and space bar chips with an optional clicks-per-second readout.
 *
 * <p>The block sits on the left edge, vertically centred: chat owns the
 * bottom-left, the tab list the top-centre, and the watermark and armour lines
 * the top-left corner. Nothing vanilla is drawn in the middle of the left edge,
 * so the block never covers information the player needs.</p>
 *
 * <p>A key that is up is a dark chip with a hairline rim; a key that is down is
 * a solid accent chip with dark ink. The press amount is eased rather than
 * swapped, so a tap reads as a short pulse instead of a one-frame flicker. Key
 * state is read from {@link KeyMapping#isDown()} every frame, so the chips
 * cannot drift from what the game actually thinks the player is pressing.</p>
 *
 * <p>Click counting is the one thing the HUD cannot read from the options, so
 * {@code MouseHandler#onPress} feeds {@link #onClick(int)}. Only presses that
 * happen while no screen is open are counted, so clicking through menus does not
 * inflate the number. The strings are rebuilt at most when a count changes.</p>
 */
public final class KeystrokesFeature extends Feature implements HudModule {
	public static final String ID = "keystrokes";

	private static final int GAP = 2;
	private static final int CLICK_WINDOW_MS = 1000;
	/** A second of clicks at 24 slots still counts a 24 CPS burst. */
	private static final int CLICK_SLOTS = 24;
	private static final float PRESS_RATE = 24.0F;

	private final long[] leftClicks = new long[CLICK_SLOTS];
	private final long[] rightClicks = new long[CLICK_SLOTS];
	/** up, left, down, right, attack, use, jump. */
	private final float[] press = new float[7];
	private final HudStyle.Animation appearance = new HudStyle.Animation();

	private AuroraConfig.HudModules settings;
	private String lmb = "";
	private String rmb = "";
	private String space = "";
	private String cpsLabel = "";
	private String cpsLine = "";
	private int leftHead;
	private int rightHead;
	private int cpsLeft = -1;
	private int cpsRight = -1;
	private String language = "";
	private long lastFrameMillis;
	private Language labels;

	public KeystrokesFeature() {
		super(ID, FeatureCategory.HUD, false);
	}

	@Override
	public void applyConfig(AuroraConfig config) {
		this.settings = config.hudModules;
	}

	/** Called from {@code MouseHandler#onPress} for every button press. */
	public void onClick(int button) {
		if (!isEnabled() || button > 1 || Minecraft.getInstance().screen != null) {
			return;
		}

		long now = Util.getMillis();

		if (button == 0) {
			leftClicks[leftHead % CLICK_SLOTS] = now;
			leftHead++;
		} else {
			rightClicks[rightHead % CLICK_SLOTS] = now;
			rightHead++;
		}
	}

	@Override
	public void tick(Minecraft client) {
		loadLabels();

		if (settings == null || !settings.keystrokesShowCps) {
			cpsLine = "";
			return;
		}

		long now = Util.getMillis();
		int left = count(leftClicks, now);
		int right = count(rightClicks, now);

		if (left != cpsLeft || right != cpsRight) {
			cpsLeft = left;
			cpsRight = right;
			cpsLine = cpsLabel + " " + left + " | " + right;
		}
	}

	@Override
	protected void onDisable() {
		cpsLine = "";
		cpsLeft = -1;
		cpsRight = -1;
		lastFrameMillis = 0L;
		appearance.reset();

		for (int index = 0; index < CLICK_SLOTS; index++) {
			leftClicks[index] = 0L;
			rightClicks[index] = 0L;
		}

		for (int index = 0; index < press.length; index++) {
			press[index] = 0.0F;
		}
	}

	public void renderAt(GuiGraphics graphics, Font font, int x, int y) {
		if (settings == null) {
			return;
		}

		Minecraft client = Minecraft.getInstance();

		if (client.player == null) {
			return;
		}

		loadLabels();
		float appear = appearance.next(1.0F, HudStyle.APPEAR_RATE);
		long now = Util.getMillis();
		float delta = lastFrameMillis == 0L ? 0.016F : Math.min(0.1F, (now - lastFrameMillis) / 1000.0F);
		lastFrameMillis = now;

		int blockWidth = blockWidth(font);
		int blockHeight = hudHeight(font);
		int drawY = y + Math.round((1.0F - appear) * 3.0F);
		HudStyle.panel(graphics, x, drawY, blockWidth, blockHeight, HudStyle.fade(HudStyle.PANEL, appear),
			HudStyle.fade(HudStyle.PANEL_EDGE, appear));

		int contentX = x + HudStyle.PAD_X;
		int cursorY = drawY + HudStyle.PAD_Y;
		int key = font.lineHeight + 4;
		int mouseWidth = Math.max(key, Math.max(font.width(lmb), font.width(rmb)) + 6);
		int wasdWidth = key * 3 + GAP * 2;
		int innerWidth = blockWidth - HudStyle.PAD_X * 2;
		boolean showSpace = settings.keystrokesShowSpace;
		int color = settings.keystrokesColor;

		// Keys are read straight from the options instead of copied into an
		// array: this method runs every frame and must not allocate.
		chip(graphics, font, contentX + (innerWidth - key) / 2, cursorY, key, key, "W", 0,
			client.options.keyUp.isDown(), color, appear, delta);
		cursorY += key + GAP;

		int rowX = contentX + (innerWidth - wasdWidth) / 2;
		chip(graphics, font, rowX, cursorY, key, key, "A", 1, client.options.keyLeft.isDown(), color, appear, delta);
		chip(graphics, font, rowX + key + GAP, cursorY, key, key, "S", 2,
			client.options.keyDown.isDown(), color, appear, delta);
		chip(graphics, font, rowX + (key + GAP) * 2, cursorY, key, key, "D", 3,
			client.options.keyRight.isDown(), color, appear, delta);
		cursorY += key + GAP;

		rowX = contentX + (innerWidth - (mouseWidth * 2 + GAP)) / 2;
		chip(graphics, font, rowX, cursorY, mouseWidth, key, lmb, 4,
			client.options.keyAttack.isDown(), color, appear, delta);
		chip(graphics, font, rowX + mouseWidth + GAP, cursorY, mouseWidth, key, rmb, 5,
			client.options.keyUse.isDown(), color, appear, delta);
		cursorY += key + GAP;

		if (showSpace) {
			chip(graphics, font, contentX, cursorY, innerWidth, key, space, 6,
				client.options.keyJump.isDown(), color, appear, delta);
			cursorY += key + GAP;
		}

		if (!cpsLine.isEmpty()) {
			graphics.drawString(font, cpsLine, contentX + (innerWidth - font.width(cpsLine)) / 2, cursorY,
				HudStyle.fade(color, appear), true);
		}
	}

	@Override
	public AuroraConfig.HudPlacement placement() {
		return settings == null ? null : settings.layout.keystrokes;
	}

	@Override
	public int hudWidth(Font font) {
		if (settings == null) {
			return 0;
		}

		loadLabels();
		return blockWidth(font);
	}

	@Override
	public int hudHeight(Font font) {
		if (settings == null) {
			return 0;
		}

		loadLabels();
		int key = font.lineHeight + 4;
		int rows = settings.keystrokesShowSpace ? 4 : 3;
		return rows * (key + GAP) + (cpsLine.isEmpty() ? 0 : font.lineHeight) + HudStyle.PAD_Y * 2;
	}

	/** Widest row of the block, including the CPS line when it is on. */
	private int blockWidth(Font font) {
		int key = font.lineHeight + 4;
		int mouseWidth = Math.max(key, Math.max(font.width(lmb), font.width(rmb)) + 6);
		int wasdWidth = key * 3 + GAP * 2;
		int width = Math.max(wasdWidth, mouseWidth * 2 + GAP);

		if (settings.keystrokesShowSpace) {
			width = Math.max(width, font.width(space) + 10);
		}

		if (!cpsLine.isEmpty()) {
			width = Math.max(width, font.width(cpsLine));
		}

		return width + HudStyle.PAD_X * 2;
	}

	private void chip(GuiGraphics graphics, Font font, int x, int y, int width, int height, String label,
			int index, boolean down, int color, float appear, float delta) {
		press[index] = HudStyle.approach(press[index], down ? 1.0F : 0.0F, PRESS_RATE, delta);
		float amount = press[index];
		int fill = HudStyle.mix(HudStyle.fade(HudStyle.CHIP, appear),
			HudStyle.fade(HudStyle.ACCENT, appear), amount);
		int ink = HudStyle.mix(HudStyle.fade(color, appear),
			HudStyle.fade(HudStyle.INK_ON_ACCENT, appear), amount);

		HudStyle.roundRect(graphics, x, y, width, height, 3, fill);

		if (amount < 0.99F) {
			int edge = HudStyle.fade(HudStyle.CHIP_EDGE, appear * (1.0F - amount));
			graphics.fill(x, y, x + width, y + 1, edge);
			graphics.fill(x, y + height - 1, x + width, y + height, edge);
			graphics.fill(x, y, x + 1, y + height, edge);
			graphics.fill(x + width - 1, y, x + width, y + height, edge);
		}

		graphics.drawString(font, label, x + (width - font.width(label)) / 2,
			y + (height - font.lineHeight) / 2, ink, true);
	}

	/**
	 * Labels are resolved lazily instead of in the constructor, because the client
	 * initializer runs before the language files are loaded. They are re-resolved
	 * when the language instance or the selected locale changes: the first tick of
	 * a session can run before the reload swaps in the real language table, and a
	 * locale-only guard would then keep the raw keys for the whole session.
	 */
	private void loadLabels() {
		String selected = Minecraft.getInstance().getLanguageManager().getSelected();
		Language current = Language.getInstance();

		if (current == labels && selected.equals(language)) {
			return;
		}

		labels = current;
		language = selected;
		lmb = Component.translatable("hud.aurora.keystrokes.lmb").getString();
		rmb = Component.translatable("hud.aurora.keystrokes.rmb").getString();
		space = Component.translatable("hud.aurora.keystrokes.space").getString();
		cpsLabel = Component.translatable("hud.aurora.keystrokes.cps").getString();

		// Force the CPS line to be rebuilt with the new label on the next tick.
		cpsLeft = -1;
		cpsRight = -1;
	}

	private static int count(long[] times, long now) {
		int count = 0;

		for (long time : times) {
			if (now - time < CLICK_WINDOW_MS) {
				count++;
			}
		}

		return count;
	}
}
