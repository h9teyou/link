package dev.aurora.client.ui.menu;

import dev.aurora.Aurora;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.camera.HurtCamFeature;
import dev.aurora.client.camera.NoBobFeature;
import dev.aurora.client.camera.ZoomFeature;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.hud.CrosshairFeature;
import dev.aurora.client.hud.HitMarkerFeature;
import dev.aurora.client.hud.HudRow;
import dev.aurora.client.hud.HudVisibilityFeature;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Aurora menu.
 *
 * <p>A single custom screen instead of a widget toolkit: the design needs a
 * sliding tab rail, a custom typeface and a dark gradient that no stock screen
 * provides. Everything is drawn from primitives, so the screen has no texture
 * dependencies and scales with the GUI.</p>
 *
 * <p>The panel is deliberately small: the world stays visible around it, which
 * is the point of an in-game settings overlay. State is written straight into
 * the live config objects and saved with the debounced writer, so the same code
 * path serves the menu, the config file and the features.</p>
 */
public final class AuroraMenuScreen extends Screen {
	private static final String[] TAB_KEYS = {
		"menu.aurora.tab.crosshair",
		"menu.aurora.tab.hud",
		"menu.aurora.tab.camera",
		"menu.aurora.tab.about"
	};
	private static final MenuIcon[] TAB_ICONS = {
		MenuIcon.CROSSHAIR,
		MenuIcon.LAYERS,
		MenuIcon.CAMERA,
		MenuIcon.SPARKLE
	};
	private static final int TAB_COUNT = TAB_KEYS.length;

	private static final int PANEL_MAX_WIDTH = 560;
	private static final int PANEL_MAX_HEIGHT = 384;
	private static final int MARGIN = 20;
	private static final int HEADER_HEIGHT = 44;
	private static final int FOOTER_HEIGHT = 36;
	private static final int RAIL_WIDTH = 136;
	private static final int TAB_HEIGHT = 30;
	private static final int TAB_GAP = 4;
	private static final int ROW_HEIGHT = 30;
	private static final int ROW_GAP = 3;
	private static final int SECTION_HEIGHT = 20;
	private static final int SECTION_GAP = 4;
	private static final int INFO_HEIGHT = 22;
	private static final int INFO_GAP = 3;
	private static final int CHIP_HEIGHT = 21;
	private static final int CHIP_GAP = 3;
	private static final float CHIP_WIDTH = 0.48F;
	private static final float CHIP_OFFSET = 0.52F;

	private static final List<ChoiceRow.Choice<AuroraConfig.CrosshairStyle>> STYLE_CHOICES = List.of(
		new ChoiceRow.Choice<>(AuroraConfig.CrosshairStyle.CROSS, "crosshair.aurora.cross"),
		new ChoiceRow.Choice<>(AuroraConfig.CrosshairStyle.CROSS_DOT, "crosshair.aurora.cross_dot"),
		new ChoiceRow.Choice<>(AuroraConfig.CrosshairStyle.DOT, "crosshair.aurora.dot"),
		new ChoiceRow.Choice<>(AuroraConfig.CrosshairStyle.CIRCLE, "crosshair.aurora.circle"),
		new ChoiceRow.Choice<>(AuroraConfig.CrosshairStyle.SQUARE, "crosshair.aurora.square"),
		new ChoiceRow.Choice<>(AuroraConfig.CrosshairStyle.DIAMOND, "crosshair.aurora.diamond"),
		new ChoiceRow.Choice<>(AuroraConfig.CrosshairStyle.TRIANGLE, "crosshair.aurora.triangle"),
		new ChoiceRow.Choice<>(AuroraConfig.CrosshairStyle.ARROW, "crosshair.aurora.arrow"),
		new ChoiceRow.Choice<>(AuroraConfig.CrosshairStyle.STAR, "crosshair.aurora.star")
	);

	private final Screen parent;
	private final AuroraClient aurora = AuroraClient.get();
	private final List<MenuWidget> rows = new ArrayList<>();
	private final float[] scroll = new float[TAB_COUNT];
	private final float[] tabPress = new float[TAB_COUNT];

	private MenuButton resetButton;
	private MenuButton doneButton;
	private ColorPickerPopup picker;
	private final String[] tabLabels = new String[TAB_COUNT];
	private String[] titleGlyphs = new String[0];
	private String[] subtitleGlyphs = new String[0];
	private String[] autosaveGlyphs = new String[0];

	private int selectedTab;
	private float open;
	private float openEase;
	private long lastFrameNanos;
	private float pillY = -1.0F;
	private float pillVelocity;
	private int pillTarget;

	private int panelX;
	private int panelY;
	private int basePanelY;
	private int panelW;
	private int panelH;
	private int railX;
	private int contentX;
	private int contentY;
	private int contentW;
	private int contentH;
	private int tabStartY;
	private int tabHeight = TAB_HEIGHT;
	private int rowX;
	private int rowW;
	private float contentHeight;

	public AuroraMenuScreen(Screen parent) {
		super(Component.translatable("menu.aurora.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		super.init();
		open = 0.0F;
		openEase = 0.0F;
		lastFrameNanos = 0L;
		pillY = -1.0F;
		pillVelocity = 0.0F;
		picker = null;

		for (int index = 0; index < TAB_COUNT; index++) {
			tabLabels[index] = Component.translatable(TAB_KEYS[index]).getString();
		}

		titleGlyphs = Draw.glyphs(Component.translatable("menu.aurora.title").getString().toUpperCase(Locale.ROOT));
		subtitleGlyphs = Draw.glyphs(
			Component.translatable("menu.aurora.subtitle").getString().toUpperCase(Locale.ROOT));
		autosaveGlyphs = Draw.glyphs(
			Component.translatable("menu.aurora.autosave").getString().toUpperCase(Locale.ROOT));

		resetButton = new MenuButton("menu.aurora.reset", false, this::resetDefaults);
		doneButton = new MenuButton("menu.aurora.done", true, this::onClose);
		rebuildRows();
	}

	private AuroraConfig config() {
		return aurora.configManager().config();
	}

	private void save() {
		aurora.configManager().saveDebounced();
	}

	// ---------------------------------------------------------------- layout

	private void layout() {
		int margin = Math.min(MARGIN, Math.max(8, height / 20));
		panelW = Math.min(width - margin * 2, PANEL_MAX_WIDTH);
		panelH = Math.min(height - margin * 2, PANEL_MAX_HEIGHT);
		panelX = (width - panelW) / 2;
		basePanelY = (height - panelH) / 2;
		// The sheet drops in from above the viewport instead of fading in place.
		panelY = basePanelY - (int) ((1.0F - openEase) * (basePanelY + panelH + 40));

		railX = panelX + panelW - RAIL_WIDTH - 10;
		contentX = panelX + 20;
		contentY = panelY + HEADER_HEIGHT;
		contentW = railX - contentX - 12;
		contentH = panelH - HEADER_HEIGHT - FOOTER_HEIGHT;
		rowX = contentX;
		rowW = contentW - 4;

		// Shrink the tabs before they can spill into the footer on a short window.
		int available = Math.max(1, contentH - 8);
		tabHeight = Math.min(TAB_HEIGHT, Math.max(18, (available - (TAB_COUNT - 1) * TAB_GAP) / TAB_COUNT));
		int tabsHeight = TAB_COUNT * tabHeight + (TAB_COUNT - 1) * TAB_GAP;
		tabStartY = contentY + Math.max(4, (contentH - tabsHeight) / 2);
		pillTarget = tabStartY + selectedTab * (tabHeight + TAB_GAP);

		float maxScroll = Math.max(0.0F, contentHeight - contentH + 6.0F);

		if (scroll[selectedTab] > maxScroll) {
			scroll[selectedTab] = maxScroll;
		}

		for (MenuWidget row : rows) {
			int left = rowX + Math.round(rowW * row.baseXFraction());
			int rowWidth = Math.max(1, Math.round(rowW * row.baseWidthFraction()));
			row.place(left, contentY + Math.round(row.baseY() - scroll[selectedTab]), rowWidth,
				Math.round(row.baseHeight()));
		}

		if (resetButton != null) {
			doneButton.place(panelX + panelW - 20 - 88, panelY + panelH - 29, 88, 22);
			resetButton.place(panelX + panelW - 20 - 88 - 8 - 104, panelY + panelH - 29, 104, 22);
		}
	}

	private float frameDelta() {
		long now = System.nanoTime();
		float delta = lastFrameNanos == 0L ? 0.016F : (now - lastFrameNanos) / 1.0E9F;
		lastFrameNanos = now;
		return Math.max(0.0F, Math.min(delta, 0.05F));
	}

	// ---------------------------------------------------------------- content

	private void rebuildRows() {
		rows.clear();
		float cursor = 0.0F;

		switch (selectedTab) {
			case 0 -> cursor = buildCrosshairTab(cursor);
			case 1 -> cursor = buildHudTab(cursor);
			case 2 -> cursor = buildCameraTab(cursor);
			default -> cursor = buildAboutTab(cursor);
		}

		contentHeight = cursor;
	}

	private float buildCrosshairTab(float cursor) {
		cursor = section(cursor, "menu.aurora.section.crosshair");
		cursor = row(cursor, new ToggleRow("feature.aurora.custom_crosshair",
			() -> aurora.features().isEnabled(CrosshairFeature.ID),
			value -> aurora.features().setEnabled(CrosshairFeature.ID, value)));
		cursor = row(cursor, new ChoiceRow<>("option.aurora.crosshair_style", STYLE_CHOICES,
			() -> config().hud.crosshairStyle,
			value -> {
				config().hud.crosshairStyle = value;
				save();
			}));
		cursor = row(cursor, new ColorRow("option.aurora.crosshair_color",
			() -> config().hud.crosshairColor,
			value -> {
				config().hud.crosshairColor = value;
				save();
			}, this::openPicker));
		cursor = row(cursor, new SliderRow("option.aurora.crosshair_scale", 0.5D, 3.0D, 0.05D,
			() -> config().hud.crosshairScale,
			value -> {
				config().hud.crosshairScale = (float) value;
				save();
			},
			value -> String.format(Locale.ROOT, "%.2fx", value)));
		cursor = row(cursor, new SliderRow("option.aurora.crosshair_gap", 0.0D, 12.0D, 1.0D,
			() -> config().hud.crosshairGap,
			value -> {
				config().hud.crosshairGap = (int) Math.round(value);
				save();
			},
			value -> Integer.toString((int) Math.round(value))));
		cursor = row(cursor, new SliderRow("option.aurora.crosshair_thickness", 1.0D, 4.0D, 1.0D,
			() -> config().hud.crosshairThickness,
			value -> {
				config().hud.crosshairThickness = (int) Math.round(value);
				save();
			},
			value -> Integer.toString((int) Math.round(value))));
		cursor = row(cursor, new SliderRow("option.aurora.crosshair_length", 1.0D, 16.0D, 1.0D,
			() -> config().hud.crosshairLength,
			value -> {
				config().hud.crosshairLength = (int) Math.round(value);
				save();
			},
			value -> Integer.toString((int) Math.round(value))));
		cursor = row(cursor, new ToggleRow("option.aurora.crosshair_outline",
			() -> config().hud.crosshairOutline,
			value -> {
				config().hud.crosshairOutline = value;
				save();
			}));
		return cursor;
	}

	private float buildHudTab(float cursor) {
		cursor = section(cursor, "menu.aurora.section.hit_marker");
		cursor = row(cursor, new ToggleRow("feature.aurora.hit_marker",
			() -> aurora.features().isEnabled(HitMarkerFeature.ID),
			value -> aurora.features().setEnabled(HitMarkerFeature.ID, value)));
		cursor = row(cursor, new ColorRow("option.aurora.hit_marker_color",
			() -> config().hud.hitMarkerColor,
			value -> {
				config().hud.hitMarkerColor = value;
				save();
			}, this::openPicker));
		cursor = row(cursor, new SliderRow("option.aurora.hit_marker_duration", 50.0D, 2000.0D, 50.0D,
			() -> config().hud.hitMarkerDurationMs,
			value -> {
				config().hud.hitMarkerDurationMs = (int) Math.round(value);
				save();
			},
			value -> Math.round(value) + " ms"));

		cursor = section(cursor, "menu.aurora.section.hud_elements");
		cursor = row(cursor, new ToggleRow("feature.aurora.hud_visibility",
			() -> aurora.features().isEnabled(HudVisibilityFeature.ID),
			value -> aurora.features().setEnabled(HudVisibilityFeature.ID, value)));

		HudRow[] hudRows = HudRow.values();

		for (int index = 0; index < hudRows.length; index += 2) {
			HudRow left = hudRows[index];
			HudRow right = index + 1 < hudRows.length ? hudRows[index + 1] : null;
			cursor = chipRow(cursor, hudChip(left), right == null ? null : hudChip(right));
		}

		return cursor;
	}

	private float buildCameraTab(float cursor) {
		cursor = section(cursor, "menu.aurora.section.zoom");
		cursor = row(cursor, new ToggleRow("feature.aurora.zoom",
			() -> aurora.features().isEnabled(ZoomFeature.ID),
			value -> aurora.features().setEnabled(ZoomFeature.ID, value)));
		cursor = row(cursor, new SliderRow("option.aurora.zoom_fov", 5.0D, 100.0D, 5.0D,
			() -> config().camera.zoomFovMultiplier * 100.0D,
			value -> {
				config().camera.zoomFovMultiplier = value / 100.0D;
				save();
			},
			value -> Math.round(value) + "%"));
		cursor = info(cursor, "option.aurora.zoom_key", text("menu.aurora.value.unbound"));

		cursor = section(cursor, "menu.aurora.section.motion");
		cursor = row(cursor, new ToggleRow("feature.aurora.no_bob",
			() -> aurora.features().isEnabled(NoBobFeature.ID),
			value -> aurora.features().setEnabled(NoBobFeature.ID, value)));
		cursor = row(cursor, new ToggleRow("feature.aurora.hurt_cam",
			() -> aurora.features().isEnabled(HurtCamFeature.ID),
			value -> aurora.features().setEnabled(HurtCamFeature.ID, value)));
		cursor = row(cursor, new SliderRow("option.aurora.damage_tilt", 0.0D, 100.0D, 5.0D,
			() -> config().camera.damageTiltMultiplier * 100.0D,
			value -> {
				config().camera.damageTiltMultiplier = value / 100.0D;
				aurora.features().applyConfig();
				save();
			},
			value -> Math.round(value) + "%"));
		return cursor;
	}

	private float buildAboutTab(float cursor) {
		cursor = section(cursor, "menu.aurora.section.about");
		cursor = info(cursor, "menu.aurora.about.version", modVersion());
		cursor = info(cursor, "menu.aurora.about.minecraft", "1.21.8");
		cursor = info(cursor, "menu.aurora.about.loader", "Fabric");
		cursor = info(cursor, "menu.aurora.about.license", "MIT");

		cursor = section(cursor, "menu.aurora.section.keys");
		cursor = info(cursor, "menu.aurora.keys.menu", text("menu.aurora.value.right_shift"));
		cursor = info(cursor, "menu.aurora.keys.zoom", text("menu.aurora.value.unbound"));
		cursor = info(cursor, "menu.aurora.keys.hint", text("menu.aurora.value.controls"));

		cursor = section(cursor, "menu.aurora.section.credits");
		cursor = info(cursor, "menu.aurora.credits.team", text("menu.aurora.value.team"));
		cursor = info(cursor, "menu.aurora.credits.built", "Java 21 / Gradle");
		return cursor;
	}

	private static String text(String key) {
		return Component.translatable(key).getString();
	}

	private static String modVersion() {
		return FabricLoader.getInstance()
			.getModContainer(Aurora.MOD_ID)
			.map(container -> container.getMetadata().getVersion().getFriendlyString())
			.orElse("dev");
	}

	private float row(float cursor, MenuWidget widget) {
		widget.setBaseY(cursor);
		widget.setBaseHeight(ROW_HEIGHT);
		rows.add(widget);
		return cursor + ROW_HEIGHT + ROW_GAP;
	}

	private float section(float cursor, String key) {
		SectionRow widget = new SectionRow(key);
		widget.setBaseY(cursor);
		widget.setBaseHeight(SECTION_HEIGHT);
		rows.add(widget);
		return cursor + SECTION_HEIGHT + SECTION_GAP;
	}

	private float info(float cursor, String key, String value) {
		InfoRow widget = new InfoRow(key, value);
		widget.setBaseY(cursor);
		widget.setBaseHeight(INFO_HEIGHT);
		rows.add(widget);
		return cursor + INFO_HEIGHT + INFO_GAP;
	}

	private float chipRow(float cursor, ChipToggle left, ChipToggle right) {
		left.setBaseY(cursor);
		left.setBaseHeight(CHIP_HEIGHT);
		left.setBaseBox(0.0F, CHIP_WIDTH);
		rows.add(left);

		if (right != null) {
			right.setBaseY(cursor);
			right.setBaseHeight(CHIP_HEIGHT);
			right.setBaseBox(CHIP_OFFSET, CHIP_WIDTH);
			rows.add(right);
		}

		return cursor + CHIP_HEIGHT + CHIP_GAP;
	}

	private ChipToggle hudChip(HudRow row) {
		return new ChipToggle("hud.aurora." + row.id(),
			() -> isHudVisible(row),
			value -> setHudVisible(row, value));
	}

	private boolean isHudVisible(HudRow row) {
		AuroraConfig.HudVisibility visibility = config().hudVisibility;

		return switch (row) {
			case HOTBAR -> visibility.hotbar;
			case HEALTH -> visibility.health;
			case HUNGER -> visibility.hunger;
			case ARMOR -> visibility.armor;
			case AIR -> visibility.air;
			case EXPERIENCE -> visibility.experience;
			case MOUNT_HEALTH -> visibility.mountHealth;
			case BOSS_BAR -> visibility.bossBar;
			case HELD_ITEM_TOOLTIP -> visibility.heldItemTooltip;
		};
	}

	private void setHudVisible(HudRow row, boolean value) {
		AuroraConfig.HudVisibility visibility = config().hudVisibility;

		switch (row) {
			case HOTBAR -> visibility.hotbar = value;
			case HEALTH -> visibility.health = value;
			case HUNGER -> visibility.hunger = value;
			case ARMOR -> visibility.armor = value;
			case AIR -> visibility.air = value;
			case EXPERIENCE -> visibility.experience = value;
			case MOUNT_HEALTH -> visibility.mountHealth = value;
			case BOSS_BAR -> visibility.bossBar = value;
			case HELD_ITEM_TOOLTIP -> visibility.heldItemTooltip = value;
		}

		save();
	}

	private void openPicker(ColorRow row) {
		picker = new ColorPickerPopup(value -> {
			row.setter().accept(value);
			save();
		}, () -> picker = null);
		picker.open(row.color(), row.x + row.width - 34, row.y + row.height, width, height);
	}

	private void resetDefaults() {
		aurora.configManager().resetToDefaults();
		aurora.features().resetToDefaults();
		rebuildRows();
	}

	// ---------------------------------------------------------------- drawing

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		float delta = frameDelta();
		open = Math.min(1.0F, open + delta / MenuTheme.OPEN_SECONDS);
		openEase = 1.0F - (1.0F - open) * (1.0F - open) * (1.0F - open) * (1.0F - open) * (1.0F - open);
		layout();

		for (int index = 0; index < TAB_COUNT; index++) {
			tabPress[index] = Math.max(0.0F, tabPress[index] - delta * 4.5F);
		}

		updatePill(delta);
		drawBackdrop(graphics);
		drawPanel(graphics);
		drawHeader(graphics);
		drawRail(graphics, mouseX, mouseY);
		drawContent(graphics, mouseX, mouseY, delta);
		drawFooter(graphics, mouseX, mouseY, delta);

		if (picker != null) {
			picker.render(graphics, mouseX, mouseY);
		}
	}

	private void updatePill(float delta) {
		if (pillY < 0.0F || open < 1.0F) {
			// While the sheet is dropping, the rail moves every frame; snapping the
			// pill avoids a spring that visibly trails the tab it belongs to.
			pillY = pillTarget;
			pillVelocity = 0.0F;
			return;
		}

		pillVelocity += (pillTarget - pillY) * 260.0F * delta;
		pillVelocity *= (float) Math.exp(-18.0F * delta);
		pillY += pillVelocity * delta;
	}

	private void drawBackdrop(GuiGraphics graphics) {
		int alpha = (int) (0x9C * openEase);
		graphics.fillGradient(0, 0, width, height, Draw.alpha(MenuTheme.BACKDROP_TOP, alpha),
			Draw.alpha(MenuTheme.BACKDROP_BOTTOM, alpha));
	}

	private void drawPanel(GuiGraphics graphics) {
		// One soft shadow pass keeps the white sheet separated from a bright sky.
		Draw.roundedRect(graphics, panelX - 2, panelY + 5, panelW + 4, panelH + 2, MenuTheme.RADIUS_PANEL + 2,
			0x14000000);
		Draw.roundedRect(graphics, panelX, panelY, panelW, panelH, MenuTheme.RADIUS_PANEL,
			MenuTheme.PANEL_BORDER);
		Draw.roundedGradient(graphics, panelX + 1, panelY + 1, panelW - 2, panelH - 2,
			MenuTheme.RADIUS_PANEL - 1, MenuTheme.PANEL_TOP, MenuTheme.PANEL_BOTTOM);
	}

	private void drawHeader(GuiGraphics graphics) {
		Font regular = MenuFont.regular();
		Font bold = MenuFont.bold();

		Logo.render(graphics, panelX + 20, panelY + 10, 24);
		Draw.spacedString(graphics, bold, titleGlyphs, panelX + 54, panelY + 11, MenuTheme.TEXT, 2, false);
		Draw.spacedString(graphics, regular, subtitleGlyphs, panelX + 54, panelY + 25, MenuTheme.MUTED, 1, false);

		graphics.fill(panelX + 16, panelY + HEADER_HEIGHT - 1, panelX + panelW - 16,
			panelY + HEADER_HEIGHT, MenuTheme.HAIRLINE);
	}

	private void drawRail(GuiGraphics graphics, int mouseX, int mouseY) {
		Font font = MenuFont.regular();
		int pillX = railX;
		int pillW = RAIL_WIDTH;
		int pillHeight = tabHeight;

		Draw.roundedRect(graphics, pillX, (int) pillY, pillW, pillHeight, pillHeight / 2, MenuTheme.SELECTED);

		for (int index = 0; index < TAB_COUNT; index++) {
			int tabY = tabStartY + index * (tabHeight + TAB_GAP);
			boolean active = index == selectedTab;
			boolean hovered = isOverTab(mouseX, mouseY, index);

			if (hovered && !active) {
				Draw.roundedRect(graphics, pillX + 1, tabY + 1, pillW - 2, tabHeight - 2,
					(tabHeight - 2) / 2, MenuTheme.ENABLED);
			}

			int iconColor = active ? MenuTheme.TEXT_ON_DARK : hovered ? MenuTheme.TEXT : MenuTheme.MUTED;
			float press = tabPress[index];
			float scale = 1.0F + 0.18F * (float) Math.sin(Math.PI * Math.min(1.0F, press));
			int iconX = railX + 14;
			int iconY = tabY + (tabHeight - 14) / 2;

			graphics.pose().pushMatrix();
			graphics.pose().translate(iconX + 7, iconY + 7);
			graphics.pose().scale(scale, scale);
			graphics.pose().translate(-7, -7);
			TAB_ICONS[index].render(graphics, 0, 0, 14, iconColor);
			graphics.pose().popMatrix();

			graphics.drawString(font, tabLabels[index], railX + 34, Draw.textY(font, tabY, tabHeight),
				active ? MenuTheme.TEXT_ON_DARK : hovered ? MenuTheme.TEXT : MenuTheme.MUTED, false);
		}

		graphics.fill(railX - 10, contentY, railX - 9, contentY + contentH, MenuTheme.HAIRLINE);
	}

	private void drawContent(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		boolean inside = mouseX >= contentX && mouseX < contentX + contentW
			&& mouseY >= contentY && mouseY < contentY + contentH;
		int localMouseX = inside ? mouseX : -10_000;
		int localMouseY = inside ? mouseY : -10_000;

		graphics.enableScissor(contentX, contentY, contentX + contentW, contentY + contentH);

		for (MenuWidget row : rows) {
			if (row.y + row.height < contentY || row.y > contentY + contentH) {
				continue;
			}

			row.render(graphics, localMouseX, localMouseY, delta);
		}

		graphics.disableScissor();
		drawScrollbar(graphics);
	}

	private void drawScrollbar(GuiGraphics graphics) {
		float maxScroll = contentHeight - contentH;

		if (maxScroll <= 0.0F) {
			return;
		}

		int barX = contentX + contentW;
		int thumbHeight = Math.max(20, (int) (contentH * contentH / contentHeight));
		int travel = contentH - thumbHeight;
		int thumbY = contentY + (int) (travel * (scroll[selectedTab] / maxScroll));

		graphics.fill(barX, contentY, barX + 2, contentY + contentH, MenuTheme.HAIRLINE);
		Draw.roundedRect(graphics, barX, thumbY, 3, thumbHeight, 2, MenuTheme.ACCENT);
	}

	private void drawFooter(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		int dividerY = panelY + panelH - FOOTER_HEIGHT;
		graphics.fill(panelX + 16, dividerY, panelX + panelW - 16, dividerY + 1, MenuTheme.HAIRLINE);
		Font font = MenuFont.regular();
		int textSpace = resetButton.x - (panelX + 20) - 12;

		if (Draw.spacedWidth(font, autosaveGlyphs, 1) <= textSpace) {
			Draw.spacedString(graphics, font, autosaveGlyphs, panelX + 20, dividerY + 11, MenuTheme.DIM, 1, false);
		}

		resetButton.render(graphics, mouseX, mouseY, delta);
		doneButton.render(graphics, mouseX, mouseY, delta);
	}

	// ---------------------------------------------------------------- input

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		layout();

		if (picker != null) {
			return picker.mouseClicked(mouseX, mouseY, button);
		}

		if (doneButton.mouseClicked(mouseX, mouseY, button)) {
			return true;
		}

		if (resetButton.mouseClicked(mouseX, mouseY, button)) {
			return true;
		}

		int tab = tabAt(mouseX, mouseY);

		if (tab >= 0) {
			if (tab != selectedTab) {
				selectedTab = tab;
				tabPress[tab] = 1.0F;
				rebuildRows();
				UiSound.click();
			}

			return true;
		}

		if (mouseX >= contentX && mouseX < contentX + contentW
			&& mouseY >= contentY && mouseY < contentY + contentH) {
			for (MenuWidget row : rows) {
				if (row.mouseClicked(mouseX, mouseY, button)) {
					return true;
				}
			}
		}

		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		if (picker != null) {
			picker.mouseDragged(mouseX, mouseY);
			return true;
		}

		for (MenuWidget row : rows) {
			row.mouseDragged(mouseX, mouseY);
		}

		return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		if (picker != null) {
			picker.mouseReleased(mouseX, mouseY);
		}

		for (MenuWidget row : rows) {
			row.mouseReleased(mouseX, mouseY);
		}

		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (picker != null) {
			return true;
		}

		if (mouseX >= contentX && mouseX < contentX + contentW
			&& mouseY >= contentY && mouseY < contentY + contentH) {
			float maxScroll = Math.max(0.0F, contentHeight - contentH + 6.0F);
			scroll[selectedTab] = Math.max(0.0F,
				Math.min(maxScroll, scroll[selectedTab] - (float) scrollY * 26.0F));
			return true;
		}

		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
			if (picker != null) {
				picker.close();
				picker = null;
				return true;
			}

			onClose();
			return true;
		}

		if (keyCode == GLFW.GLFW_KEY_RIGHT) {
			selectTab((selectedTab + 1) % TAB_COUNT);
			return true;
		}

		if (keyCode == GLFW.GLFW_KEY_LEFT) {
			selectTab((selectedTab + TAB_COUNT - 1) % TAB_COUNT);
			return true;
		}

		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	private void selectTab(int tab) {
		if (tab == selectedTab) {
			return;
		}

		selectedTab = tab;
		tabPress[tab] = 1.0F;
		rebuildRows();
		UiSound.click();
	}

	private int tabAt(double mouseX, double mouseY) {
		if (mouseX < railX || mouseX >= railX + RAIL_WIDTH) {
			return -1;
		}

		for (int index = 0; index < TAB_COUNT; index++) {
			int tabY = tabStartY + index * (tabHeight + TAB_GAP);

			if (mouseY >= tabY && mouseY < tabY + tabHeight) {
				return index;
			}
		}

		return -1;
	}

	private boolean isOverTab(double mouseX, double mouseY, int index) {
		int tabY = tabStartY + index * (tabHeight + TAB_GAP);
		return mouseX >= railX && mouseX < railX + RAIL_WIDTH
			&& mouseY >= tabY && mouseY < tabY + tabHeight;
	}

	@Override
	public void onClose() {
		aurora.configManager().flush();

		if (minecraft != null) {
			minecraft.setScreen(parent);
		}
	}

	@Override
	public boolean isPauseScreen() {
		// Vanilla behaviour: in singleplayer, opening a screen pauses the world.
		// Keeping the world ticking would let mobs hit a player who cannot move,
		// which is a gameplay change Aurora must not make.
		return true;
	}
}
