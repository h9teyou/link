package dev.aurora.client.ui.menu;

import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureManager;
import dev.aurora.client.hud.ArmorHudFeature;
import dev.aurora.client.hud.EffectsHudFeature;
import dev.aurora.client.hud.HudManager;
import dev.aurora.client.hud.HudModule;
import dev.aurora.client.hud.KeystrokesFeature;
import dev.aurora.client.hud.StatsHudFeature;
import dev.aurora.client.hud.TargetHudFeature;
import dev.aurora.client.hud.WatermarkFeature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Full-screen editor for the Aurora HUD layout.
 *
 * <p>The world stays visible and running: this is a placement tool, not a
 * settings page, and a module is easier to judge against the real scene than
 * against a mock. Each module is drawn in place inside a thin box with its name
 * on a chip; dragging moves it, and releasing snaps it to the nearest of the six
 * anchors. The anchor is what makes a readout stay on the right or bottom when
 * the window changes size, so the editor stores an anchor plus an offset rather
 * than a raw pixel position.</p>
 *
 * <p>Only modules that implement {@link HudModule} appear here; the hit marker
 * and the crosshair are centred feedback and deliberately stay fixed. The
 * editor allocates only when it is constructed and when a label is resolved, so
 * dragging runs without per-frame garbage.</p>
 *
 * <p>While the editor is open it suspends {@link HudManager}'s module layers and
 * draws the modules itself, because a drag has to preview a position the config
 * does not have yet. The suspension is cleared in {@link #removed()}, which runs
 * for every way out of the screen.</p>
 */
public final class HudEditorScreen extends Screen {
	private static final int VEIL = 0x66000000;
	private static final int BOX = 0x14000000;
	private static final int BOX_HOVER = 0x2EEDE9E2;
	private static final int EDGE = 0x59FFFFFF;
	private static final int EDGE_ON = 0xFFEDE9E2;
	private static final int LABEL_BG_ON = 0xFFEDE9E2;
	private static final int PLACEHOLDER_PADDING = 8;
	private static final int CHIP_HEIGHT = 30;
	private static final int NUDGE = 1;
	private static final int NUDGE_FAST = 10;

	private final Screen parent;
	private final Entry[] entries;
	private final String title;
	private final String hint;
	private final String offSuffix;
	private String displayHint = "";

	private int chipX;
	private int chipY;
	private int chipWidth;
	private int chipHeight;
	private int dragIndex = -1;
	private int dragOffsetX;
	private int dragOffsetY;
	private int selected = -1;
	private int hovered = -1;

	public HudEditorScreen(Screen parent) {
		super(Component.translatable("screen.aurora.hud_editor.title"));
		this.parent = parent;
		this.title = Component.translatable("screen.aurora.hud_editor.title").getString();
		this.hint = Component.translatable("screen.aurora.hud_editor.hint").getString();
		this.offSuffix = Component.translatable("screen.aurora.hud_editor.off").getString();
		AuroraClient aurora = AuroraClient.get();
		FeatureManager features = aurora.features();
		this.entries = new Entry[] {
			new Entry(features.get(WatermarkFeature.ID, WatermarkFeature.class),
				"feature.aurora.watermark", AuroraConfig.HudAnchor.TOP_LEFT, 2, 2),
			new Entry(features.get(EffectsHudFeature.ID, EffectsHudFeature.class),
				"feature.aurora.effects_hud", AuroraConfig.HudAnchor.TOP_RIGHT, 2, 2),
			new Entry(features.get(ArmorHudFeature.ID, ArmorHudFeature.class),
				"feature.aurora.armor_hud", AuroraConfig.HudAnchor.TOP_LEFT, 2, 15),
			new Entry(features.get(StatsHudFeature.ID, StatsHudFeature.class),
				"feature.aurora.stats_hud", AuroraConfig.HudAnchor.BOTTOM_RIGHT, 2, 2),
			new Entry(features.get(KeystrokesFeature.ID, KeystrokesFeature.class),
				"feature.aurora.keystrokes", AuroraConfig.HudAnchor.MIDDLE_LEFT, 2, 0),
			new Entry(features.get(TargetHudFeature.ID, TargetHudFeature.class),
				"feature.aurora.target_hud", AuroraConfig.HudAnchor.TOP_CENTER, 0, 36)
		};
	}

	@Override
	protected void init() {
		super.init();
		// The layer and this screen would otherwise draw every module twice.
		HudManager.suspendModules();
		Font body = MenuFont.regular();
		Font bold = MenuFont.bold();
		displayHint = Draw.trim(body, hint, Math.max(56, width - 48));
		chipWidth = Math.min(Math.max(80, width - 24), Math.max(bold.width(title), body.width(displayHint)) + 24);
		chipHeight = CHIP_HEIGHT;
		chipX = (width - chipWidth) / 2;
		// Above the hotbar rather than on top of it.
		chipY = height - 26 - chipHeight;
	}

	@Override
	public void removed() {
		HudManager.resumeModules();
		super.removed();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		// A dim, not a blur: the point of the editor is to see the modules and
		// the world they sit on sharply.
		graphics.fill(0, 0, width, height, VEIL);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		Font font = MenuFont.regular();
		layout(mouseX, mouseY);
		hovered = pick(mouseX, mouseY);

		for (Entry entry : entries) {
			graphics.fill(entry.x, entry.y, entry.x + entry.width, entry.y + entry.height,
				isActive(entry) ? BOX_HOVER : BOX);
		}

		for (Entry entry : entries) {
			drawContent(graphics, entry);
		}

		for (Entry entry : entries) {
			drawChrome(graphics, entry, font);
		}

		drawHint(graphics);
	}

	private boolean isActive(Entry entry) {
		return entry == at(hovered) || entry == at(dragIndex) || entry == at(selected);
	}

	private Entry at(int index) {
		return index >= 0 && index < entries.length ? entries[index] : null;
	}

	private void layout(int mouseX, int mouseY) {
		Minecraft minecraft = Minecraft.getInstance();

		for (int index = 0; index < entries.length; index++) {
			Entry entry = entries[index];
			int moduleWidth = entry.module.hudWidth(minecraft.font);
			int moduleHeight = entry.module.hudHeight(minecraft.font);
			entry.placeholder = moduleWidth <= 0 || moduleHeight <= 0;
			entry.width = entry.placeholder ? placeholderWidth(entry) : moduleWidth;
			entry.height = entry.placeholder ? minecraft.font.lineHeight + PLACEHOLDER_PADDING : moduleHeight;

			if (index == dragIndex) {
				entry.x = clamp(mouseX - dragOffsetX, 0, width - entry.width);
				entry.y = clamp(mouseY - dragOffsetY, 0, height - entry.height);
				continue;
			}

			AuroraConfig.HudPlacement placement = entry.module.placement();

			if (placement == null) {
				entry.x = 2;
				entry.y = 2;
			} else {
				entry.x = placement.originX(entry.width, width);
				entry.y = placement.originY(entry.height, height);
			}
		}
	}

	private void drawContent(GuiGraphics graphics, Entry entry) {
		if (!entry.module.isEnabled() || entry.placeholder) {
			Font font = MenuFont.regular();
			int textY = entry.y + (entry.height - font.lineHeight) / 2;
			String label = entry.module.isEnabled() ? entry.label : entry.disabledLabel;
			graphics.drawString(font, Draw.trim(font, label, entry.width - 10), entry.x + 5, textY,
				MenuTheme.MUTED, false);
			return;
		}

		entry.module.renderAt(graphics, Minecraft.getInstance().font, entry.x, entry.y);
	}

	/**
	 * Width of the stand-in box for a module that has nothing to draw (no
	 * armour equipped, no active effect). It is sized to its own name so it
	 * reads as a placeholder chip rather than an empty frame.
	 */
	private int placeholderWidth(Entry entry) {
		Font font = MenuFont.regular();
		String label = entry.module.isEnabled() ? entry.label : entry.disabledLabel;
		return Math.max(40, font.width(label) + 10);
	}

	private void drawChrome(GuiGraphics graphics, Entry entry, Font font) {
		boolean active = isActive(entry);
		int edge = active ? EDGE_ON : EDGE;

		graphics.fill(entry.x, entry.y, entry.x + entry.width, entry.y + 1, edge);
		graphics.fill(entry.x, entry.y + entry.height - 1, entry.x + entry.width, entry.y + entry.height, edge);
		graphics.fill(entry.x, entry.y, entry.x + 1, entry.y + entry.height, edge);
		graphics.fill(entry.x + entry.width - 1, entry.y, entry.x + entry.width, entry.y + entry.height, edge);

		// The name is hover feedback, not a permanent caption: five permanent
		// chips collide at the top-left corner where two modules are stacked.
		if (!active) {
			return;
		}

		int labelWidth = font.width(entry.label) + 8;
		int labelX = clamp(entry.x, 1, Math.max(1, width - labelWidth - 1));
		int labelY = entry.y >= 13 ? entry.y - 12 : entry.y + entry.height + 1;

		if (labelY + 11 > height) {
			// Bottom edge: fall back to the inside so the chip stays on screen.
			labelY = entry.y + 1;
		}

		graphics.fill(labelX, labelY, labelX + labelWidth, labelY + 11, LABEL_BG_ON);
		graphics.drawString(font, entry.label, labelX + 4, labelY + 2, MenuTheme.TEXT_ON_ACCENT, false);
	}

	private void drawHint(GuiGraphics graphics) {
		Draw.roundedRect(graphics, chipX, chipY, chipWidth, chipHeight, MenuTheme.RADIUS_PANEL, 0xE61A1917);
		graphics.drawString(MenuFont.bold(), title, chipX + 12, chipY + 6, MenuTheme.TEXT, false);
		graphics.drawString(MenuFont.regular(), displayHint, chipX + 12, chipY + 17, MenuTheme.MUTED, false);
	}

	/** Topmost module under the pointer, or -1. The hint chip is not a target. */
	private int pick(double mouseX, double mouseY) {
		if (mouseX >= chipX && mouseX < chipX + chipWidth && mouseY >= chipY && mouseY < chipY + chipHeight) {
			return -1;
		}

		for (int index = entries.length - 1; index >= 0; index--) {
			Entry entry = entries[index];

			if (mouseX >= entry.x - 2 && mouseX < entry.x + entry.width + 2
					&& mouseY >= entry.y - 2 && mouseY < entry.y + entry.height + 2) {
				return index;
			}
		}

		return -1;
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		int index = pick(mouseX, mouseY);

		if (index < 0) {
			selected = -1;
			return super.mouseClicked(mouseX, mouseY, button);
		}

		selected = index;
		Entry entry = entries[index];

		if (button == 0) {
			dragIndex = index;
			dragOffsetX = (int) mouseX - entry.x;
			dragOffsetY = (int) mouseY - entry.y;
			UiSound.click();
			return true;
		}

		if (button == 1) {
			reset(entry);
			UiSound.toggle();
			return true;
		}

		return true;
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		if (dragIndex < 0 || button != 0) {
			return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
		}

		// layout() applies the clamped preview from the pointer position.
		return true;
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		if (dragIndex < 0) {
			return super.mouseReleased(mouseX, mouseY, button);
		}

		if (button == 0) {
			Entry entry = entries[dragIndex];
			AuroraConfig.HudPlacement placement = entry.module.placement();

			if (placement != null) {
				int originX = clamp((int) mouseX - dragOffsetX, 0, width - entry.width);
				int originY = clamp((int) mouseY - dragOffsetY, 0, height - entry.height);
				placement.snapTo(originX, originY, entry.width, entry.height, width, height);
				save();
			}
		}

		dragIndex = -1;
		return true;
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (keyCode == GLFW.GLFW_KEY_R) {
			resetAll();
			return true;
		}

		int step = hasShiftDown() ? NUDGE_FAST : NUDGE;

		if (selected >= 0) {
			AuroraConfig.HudPlacement placement = entries[selected].module.placement();

			if (placement != null) {
				switch (keyCode) {
					case GLFW.GLFW_KEY_LEFT -> {
						placement.nudge(-step, 0);
						save();
						return true;
					}
					case GLFW.GLFW_KEY_RIGHT -> {
						placement.nudge(step, 0);
						save();
						return true;
					}
					case GLFW.GLFW_KEY_UP -> {
						placement.nudge(0, -step);
						save();
						return true;
					}
					case GLFW.GLFW_KEY_DOWN -> {
						placement.nudge(0, step);
						save();
						return true;
					}
					default -> {
					}
				}
			}
		}

		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public void onClose() {
		save();
		minecraft.setScreen(parent);
	}

	private void reset(Entry entry) {
		AuroraConfig.HudPlacement placement = entry.module.placement();

		if (placement != null) {
			placement.anchor = entry.defaultAnchor;
			placement.x = entry.defaultX;
			placement.y = entry.defaultY;
			save();
		}
	}

	private void resetAll() {
		for (Entry entry : entries) {
			AuroraConfig.HudPlacement placement = entry.module.placement();

			if (placement != null) {
				placement.anchor = entry.defaultAnchor;
				placement.x = entry.defaultX;
				placement.y = entry.defaultY;
			}
		}

		save();
	}

	private static void save() {
		AuroraClient.get().configManager().save();
	}

	private static int clamp(int value, int minimum, int maximum) {
		return Math.max(minimum, Math.min(maximum, value));
	}

	/** One movable module plus the defaults a reset restores. */
	private final class Entry {
		private final HudModule module;
		private final String label;
		private final String disabledLabel;
		private final AuroraConfig.HudAnchor defaultAnchor;
		private final int defaultX;
		private final int defaultY;
		private int x;
		private int y;
		private int width;
		private int height;
		private boolean placeholder;

		private Entry(HudModule module, String labelKey, AuroraConfig.HudAnchor defaultAnchor,
				int defaultX, int defaultY) {
			this.module = module;
			this.label = Component.translatable(labelKey).getString();
			this.disabledLabel = label + " \u00b7 " + offSuffix;
			this.defaultAnchor = defaultAnchor;
			this.defaultX = defaultX;
			this.defaultY = defaultY;
		}
	}
}
