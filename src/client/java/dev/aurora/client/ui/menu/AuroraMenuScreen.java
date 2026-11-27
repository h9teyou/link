package dev.aurora.client.ui.menu;

import dev.aurora.Aurora;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureIds;
import dev.aurora.client.hud.ArmorHudFeature;
import dev.aurora.client.hud.DeathCoordsFeature;
import dev.aurora.client.hud.EffectsHudFeature;
import dev.aurora.client.hud.HudRow;
import dev.aurora.client.hud.WatermarkFeature;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * The Aurora menu.
 *
 * <p>A centred, non-fullscreen window over a lightly blurred world. A tab rail
 * on the left selects a category and the right side is a single scrollable list
 * of rows. Keeping one list instead of several columns is what lets the feature
 * set grow without shrinking every control to an unreadable width.</p>
 *
 * <p>Layout is a pure function of the GUI-scaled window. State is written
 * straight into the live config objects and saved with the debounced writer, so
 * the menu, the config file and the features share one code path.</p>
 */
public final class AuroraMenuScreen extends Screen {
	private static final int ROW_HEIGHT = 24;
	private static final int SLIDER_HEIGHT = 30;
	private static final int CHOICE_HEIGHT = 38;
	private static final int CHIP_HEIGHT = 21;
	private static final int INFO_HEIGHT = 21;
	private static final int BUTTON_HEIGHT = 24;
	private static final int SUBHEADER_HEIGHT = 15;
	private static final int ROW_GAP = 3;

	private static final float CHIP_WIDTH = 0.485F;
	private static final float CHIP_OFFSET = 0.515F;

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

	private static final List<ChoiceRow.Choice<AuroraConfig.TimePreset>> TIME_CHOICES = List.of(
		new ChoiceRow.Choice<>(AuroraConfig.TimePreset.DAWN, "time.aurora.dawn"),
		new ChoiceRow.Choice<>(AuroraConfig.TimePreset.MORNING, "time.aurora.morning"),
		new ChoiceRow.Choice<>(AuroraConfig.TimePreset.DAY, "time.aurora.day"),
		new ChoiceRow.Choice<>(AuroraConfig.TimePreset.EVENING, "time.aurora.evening"),
		new ChoiceRow.Choice<>(AuroraConfig.TimePreset.SUNSET, "time.aurora.sunset"),
		new ChoiceRow.Choice<>(AuroraConfig.TimePreset.NIGHT, "time.aurora.night"),
		new ChoiceRow.Choice<>(AuroraConfig.TimePreset.CUSTOM, "time.aurora.custom")
	);

	private static final List<ChoiceRow.Choice<AuroraConfig.AspectRatioPreset>> ASPECT_CHOICES = List.of(
		new ChoiceRow.Choice<>(AuroraConfig.AspectRatioPreset.VANILLA, "aspect.aurora.vanilla"),
		new ChoiceRow.Choice<>(AuroraConfig.AspectRatioPreset.RATIO_16_9, "aspect.aurora.16_9"),
		new ChoiceRow.Choice<>(AuroraConfig.AspectRatioPreset.RATIO_16_10, "aspect.aurora.16_10"),
		new ChoiceRow.Choice<>(AuroraConfig.AspectRatioPreset.RATIO_21_9, "aspect.aurora.21_9"),
		new ChoiceRow.Choice<>(AuroraConfig.AspectRatioPreset.RATIO_4_3, "aspect.aurora.4_3"),
		new ChoiceRow.Choice<>(AuroraConfig.AspectRatioPreset.CUSTOM, "aspect.aurora.custom")
	);

	private final Screen parent;
	private final AuroraClient aurora = AuroraClient.get();
	private final List<Tab> tabs = new ArrayList<>();

	private MenuButton resetButton;
	private MenuButton doneButton;
	private ColorPickerPopup picker;
	private String[] titleGlyphs = new String[0];

	private float open;
	private float openEase;
	private long lastFrameNanos;
	private int activeTab;

	private int panelX;
	private int panelY;
	private int panelWidth;
	private int panelHeight;
	private int sidebarWidth;
	private int headerHeight;
	private int footerHeight;
	private int contentX;
	private int contentY;
	private int contentWidth;
	private int contentHeight;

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
		activeTab = 0;
		picker = null;

		titleGlyphs = Draw.glyphs(Component.translatable("menu.aurora.title").getString().toUpperCase(Locale.ROOT));
		resetButton = new MenuButton("menu.aurora.reset", false, this::resetDefaults);
		doneButton = new MenuButton("menu.aurora.done", true, this::onClose);
		rebuildTabs();
	}

	private AuroraConfig config() {
		return aurora.configManager().config();
	}

	private void save() {
		aurora.configManager().saveDebounced();
	}

	// ---------------------------------------------------------------- layout

	private void layout() {
		int margin = Math.max(10, Math.min(24, width / 40));
		panelWidth = Math.max(1, Math.min(640, width - margin * 2));
		panelHeight = Math.max(1, Math.min(440, height - margin * 2));
		panelX = (width - panelWidth) / 2;
		panelY = (height - panelHeight) / 2;

		sidebarWidth = Math.min(136, Math.max(86, panelWidth / 4));
		headerHeight = Math.min(56, Math.max(40, panelHeight / 8));
		footerHeight = Math.min(46, Math.max(36, panelHeight / 9));
		contentX = panelX + sidebarWidth + 14;
		contentY = panelY + headerHeight;
		contentWidth = Math.max(1, panelWidth - sidebarWidth - 28);
		contentHeight = Math.max(1, panelHeight - headerHeight - footerHeight);

		int available = Math.max(1, panelHeight - headerHeight - footerHeight);
		// Two-pixel gaps and 12 px tabs keep the rail inside the window down to
		// 320×180 GUI units; below that vanilla's own screens stop fitting too.
		int tabGap = available < 120 ? 2 : 4;
		int tabHeight = Math.max(12, Math.min(28, (available - tabGap * (tabs.size() - 1)) / tabs.size()));
		int tabX = panelX + 10;
		int tabWidth = sidebarWidth - 20;
		int tabY = panelY + headerHeight;

		for (Tab tab : tabs) {
			tab.x = tabX;
			tab.y = tabY;
			tab.width = tabWidth;
			tab.height = tabHeight;
			tabY += tabHeight + tabGap;
		}

		Tab tab = tabs.get(activeTab);
		float total = tab.contentHeight;
		tab.maxScroll = Math.max(0.0F, total - contentHeight);
		tab.scroll = Math.max(0.0F, Math.min(tab.maxScroll, tab.scroll));

		float slide = -(1.0F - openEase) * 18.0F;
		float cursorY = contentY - tab.scroll + slide;

		for (MenuWidget widget : tab.widgets) {
			int widgetX = contentX + Math.round(contentWidth * widget.baseXFraction());
			int widgetWidth = Math.max(1, Math.round(contentWidth * widget.baseWidthFraction()));
			widget.place(widgetX, Math.round(cursorY + widget.baseY()), widgetWidth,
				Math.round(widget.baseHeight()));
		}

		int buttonWidth = Math.max(60, Math.min(150, (contentWidth - 10) / 2));
		int buttonY = panelY + panelHeight - footerHeight + (footerHeight - BUTTON_HEIGHT) / 2;
		resetButton.place(contentX, buttonY, buttonWidth, BUTTON_HEIGHT);
		doneButton.place(contentX + contentWidth - buttonWidth, buttonY, buttonWidth, BUTTON_HEIGHT);
	}

	private float frameDelta() {
		long now = System.nanoTime();
		float delta = lastFrameNanos == 0L ? 0.016F : (now - lastFrameNanos) / 1.0E9F;
		lastFrameNanos = now;
		return Math.max(0.0F, Math.min(delta, 0.05F));
	}

	// ---------------------------------------------------------------- content

	private void rebuildTabs() {
		tabs.clear();

		TabBuilder crosshair = new TabBuilder("menu.aurora.column.crosshair")
			.feature("feature.aurora.custom_crosshair", FeatureIds.CUSTOM_CROSSHAIR)
			.choice("option.aurora.crosshair_style", STYLE_CHOICES,
				() -> config().hud.crosshairStyle,
				value -> {
					config().hud.crosshairStyle = value;
					save();
				})
			.color("option.aurora.crosshair_color",
				() -> config().hud.crosshairColor,
				value -> {
					config().hud.crosshairColor = value;
					save();
				})
			.slider("option.aurora.crosshair_scale", 0.5D, 3.0D, 0.05D,
				() -> config().hud.crosshairScale,
				value -> {
					config().hud.crosshairScale = (float) value;
					save();
				},
				value -> String.format(Locale.ROOT, "%.2fx", value))
			.slider("option.aurora.crosshair_gap", 0.0D, 12.0D, 1.0D,
				() -> config().hud.crosshairGap,
				value -> {
					config().hud.crosshairGap = (int) Math.round(value);
					save();
				},
				value -> Integer.toString((int) Math.round(value)))
			.slider("option.aurora.crosshair_thickness", 1.0D, 4.0D, 1.0D,
				() -> config().hud.crosshairThickness,
				value -> {
					config().hud.crosshairThickness = (int) Math.round(value);
					save();
				},
				value -> Integer.toString((int) Math.round(value)))
			.slider("option.aurora.crosshair_length", 1.0D, 16.0D, 1.0D,
				() -> config().hud.crosshairLength,
				value -> {
					config().hud.crosshairLength = (int) Math.round(value);
					save();
				},
				value -> Integer.toString((int) Math.round(value)))
			.toggle("option.aurora.crosshair_outline",
				() -> config().hud.crosshairOutline,
				value -> {
					config().hud.crosshairOutline = value;
					save();
				});
		crosshair.finish();

		TabBuilder hud = new TabBuilder("menu.aurora.column.hud")
			.feature("feature.aurora.hit_marker", FeatureIds.HIT_MARKER)
			.color("option.aurora.hit_marker_color",
				() -> config().hud.hitMarkerColor,
				value -> {
					config().hud.hitMarkerColor = value;
					save();
				})
			.slider("option.aurora.hit_marker_duration", 50.0D, 2000.0D, 50.0D,
				() -> config().hud.hitMarkerDurationMs,
				value -> {
					config().hud.hitMarkerDurationMs = (int) Math.round(value);
					save();
				},
				value -> Math.round(value) + " ms")
			.feature("feature.aurora.hud_visibility", FeatureIds.HUD_VISIBILITY);

		HudRow[] hudRows = HudRow.values();

		for (int index = 0; index < hudRows.length; index += 2) {
			hud.chipPair(hudChip(hudRows[index]),
				index + 1 < hudRows.length ? hudChip(hudRows[index + 1]) : null);
		}

		hud.subheader("menu.aurora.section.hud_modules")
			.feature("feature.aurora.watermark", WatermarkFeature.ID)
			.feature("feature.aurora.effects_hud", EffectsHudFeature.ID)
			.feature("feature.aurora.armor_hud", ArmorHudFeature.ID)
			.feature("feature.aurora.death_coords", DeathCoordsFeature.ID);
		hud.finish();

		TabBuilder camera = new TabBuilder("menu.aurora.column.camera")
			.feature("feature.aurora.zoom", FeatureIds.ZOOM)
			.slider("option.aurora.zoom_fov", 5.0D, 100.0D, 5.0D,
				() -> config().camera.zoomFovMultiplier * 100.0D,
				value -> {
					config().camera.zoomFovMultiplier = value / 100.0D;
					save();
				},
				value -> Math.round(value) + "%")
			.feature("feature.aurora.no_bob", FeatureIds.NO_BOB)
			.feature("feature.aurora.hurt_cam", FeatureIds.HURT_CAM)
			.slider("option.aurora.damage_tilt", 0.0D, 100.0D, 5.0D,
				() -> config().camera.damageTiltMultiplier * 100.0D,
				value -> {
					config().camera.damageTiltMultiplier = value / 100.0D;
					aurora.features().applyConfig();
					save();
				},
				value -> Math.round(value) + "%")
			.subheader("menu.aurora.section.aspect")
			.feature("feature.aurora.aspect_ratio", FeatureIds.ASPECT_RATIO)
			.choice("option.aurora.aspect_preset", ASPECT_CHOICES,
				() -> config().visuals.aspectRatio,
				value -> {
					config().visuals.aspectRatio = value;
					save();
				})
			.slider("option.aurora.custom_aspect", 0.5D, 3.0D, 0.01D,
				() -> config().visuals.customAspect,
				value -> {
					config().visuals.customAspect = value;
					save();
				},
				value -> String.format(Locale.ROOT, "%.2f:1", value));
		camera.finish();

		TabBuilder visuals = new TabBuilder("menu.aurora.column.visuals")
			.subheader("menu.aurora.section.world")
			.feature("feature.aurora.time_changer", FeatureIds.TIME_CHANGER)
			.choice("option.aurora.time_preset", TIME_CHOICES,
				() -> config().visuals.timePreset,
				value -> {
					config().visuals.timePreset = value;
					save();
				})
			.slider("option.aurora.custom_time", 0.0D, 23999.0D, 100.0D,
				() -> config().visuals.customTime,
				value -> {
					config().visuals.customTime = (int) Math.round(value);
					save();
				},
				value -> Integer.toString((int) Math.round(value)))
			.feature("feature.aurora.fullbright", FeatureIds.FULLBRIGHT)
			.slider("option.aurora.gamma", 1.0D, 10.0D, 0.5D,
				() -> config().visuals.gamma,
				value -> {
					config().visuals.gamma = value;
					save();
				},
				value -> String.format(Locale.ROOT, "%.1f", value))
			.feature("feature.aurora.fog", FeatureIds.FOG)
			.color("option.aurora.fog_color",
				() -> config().visuals.fogColor,
				value -> {
					config().visuals.fogColor = value;
					save();
				})
			.slider("option.aurora.fog_density", 0.0D, 2.0D, 0.05D,
				() -> config().visuals.fogDensity,
				value -> {
					config().visuals.fogDensity = value;
					save();
				},
				value -> Math.round(value * 100.0D) + "%")
			.subheader("menu.aurora.section.screen")
			.feature("feature.aurora.particles", FeatureIds.PARTICLES)
			.slider("option.aurora.particle_multiplier", 0.0D, 1.0D, 0.05D,
				() -> config().visuals.particleMultiplier,
				value -> {
					config().visuals.particleMultiplier = value;
					save();
				},
				value -> Math.round(value * 100.0D) + "%")
			.feature("feature.aurora.streamer_mode", FeatureIds.STREAMER_MODE)
			.subheader("menu.aurora.section.removals")
			.feature("feature.aurora.remove_fire", FeatureIds.REMOVE_FIRE)
			.feature("feature.aurora.remove_water", FeatureIds.REMOVE_WATER)
			.feature("feature.aurora.remove_vignette", FeatureIds.REMOVE_VIGNETTE)
			.feature("feature.aurora.remove_pumpkin", FeatureIds.REMOVE_PUMPKIN)
			.feature("feature.aurora.remove_scoreboard", FeatureIds.REMOVE_SCOREBOARD)
			.subheader("menu.aurora.section.view_model")
			.feature("feature.aurora.view_model", FeatureIds.VIEW_MODEL)
			.slider("option.aurora.right_hand_x", -1.0D, 1.0D, 0.05D,
				() -> config().visuals.rightHandX,
				value -> {
					config().visuals.rightHandX = (float) value;
					save();
				},
				value -> String.format(Locale.ROOT, "%.2f", value))
			.slider("option.aurora.right_hand_y", -1.0D, 1.0D, 0.05D,
				() -> config().visuals.rightHandY,
				value -> {
					config().visuals.rightHandY = (float) value;
					save();
				},
				value -> String.format(Locale.ROOT, "%.2f", value))
			.slider("option.aurora.right_hand_z", -1.0D, 1.0D, 0.05D,
				() -> config().visuals.rightHandZ,
				value -> {
					config().visuals.rightHandZ = (float) value;
					save();
				},
				value -> String.format(Locale.ROOT, "%.2f", value))
			.slider("option.aurora.right_scale", 0.1D, 2.0D, 0.05D,
				() -> config().visuals.rightScale,
				value -> {
					config().visuals.rightScale = (float) value;
					save();
				},
				value -> String.format(Locale.ROOT, "%.2fx", value))
			.slider("option.aurora.left_hand_x", -1.0D, 1.0D, 0.05D,
				() -> config().visuals.leftHandX,
				value -> {
					config().visuals.leftHandX = (float) value;
					save();
				},
				value -> String.format(Locale.ROOT, "%.2f", value))
			.slider("option.aurora.left_hand_y", -1.0D, 1.0D, 0.05D,
				() -> config().visuals.leftHandY,
				value -> {
					config().visuals.leftHandY = (float) value;
					save();
				},
				value -> String.format(Locale.ROOT, "%.2f", value))
			.slider("option.aurora.left_hand_z", -1.0D, 1.0D, 0.05D,
				() -> config().visuals.leftHandZ,
				value -> {
					config().visuals.leftHandZ = (float) value;
					save();
				},
				value -> String.format(Locale.ROOT, "%.2f", value))
			.slider("option.aurora.left_scale", 0.1D, 2.0D, 0.05D,
				() -> config().visuals.leftScale,
				value -> {
					config().visuals.leftScale = (float) value;
					save();
				},
				value -> String.format(Locale.ROOT, "%.2fx", value));
		visuals.finish();

		TabBuilder ui = new TabBuilder("menu.aurora.column.interface")
			.subheader("menu.aurora.section.hud_modules")
			.feature("feature.aurora.watermark", WatermarkFeature.ID)
			.color("option.aurora.watermark_color",
				() -> config().hudModules.watermarkColor,
				value -> {
					config().hudModules.watermarkColor = value;
					save();
				})
			.toggle("option.aurora.watermark_version",
				() -> config().hudModules.watermarkShowVersion,
				value -> {
					config().hudModules.watermarkShowVersion = value;
					aurora.features().applyConfig();
					save();
				})
			.feature("feature.aurora.effects_hud", EffectsHudFeature.ID)
			.color("option.aurora.effects_color",
				() -> config().hudModules.effectsColor,
				value -> {
					config().hudModules.effectsColor = value;
					save();
				})
			.toggle("option.aurora.effects_duration",
				() -> config().hudModules.effectsShowDuration,
				value -> {
					config().hudModules.effectsShowDuration = value;
					save();
				})
			.feature("feature.aurora.armor_hud", ArmorHudFeature.ID)
			.color("option.aurora.armor_color",
				() -> config().hudModules.armorColor,
				value -> {
					config().hudModules.armorColor = value;
					save();
				})
			.toggle("option.aurora.armor_percentage",
				() -> config().hudModules.armorShowPercentage,
				value -> {
					config().hudModules.armorShowPercentage = value;
					save();
				})
			.feature("feature.aurora.death_coords", DeathCoordsFeature.ID)
			.subheader("menu.aurora.section.controls")
			.info("menu.aurora.keys.menu", text("menu.aurora.value.right_shift"))
			.info("option.aurora.zoom_key", text("menu.aurora.value.unbound"));
		ui.finish();

		TabBuilder about = new TabBuilder("menu.aurora.column.about")
			.info("menu.aurora.about.version", modVersion())
			.info("menu.aurora.about.minecraft", "1.21.8")
			.info("menu.aurora.about.loader", "Fabric")
			.info("menu.aurora.about.license", "MIT")
			.info("menu.aurora.credits.team", text("menu.aurora.value.team"))
			.info("menu.aurora.credits.built", "Java 21");
		about.finish();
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
		picker = null;

		for (Tab tab : tabs) {
			tab.scroll = 0.0F;
		}
	}

	// ---------------------------------------------------------------- drawing

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		if (minecraft != null && minecraft.level != null) {
			// Blur the world behind the window. Vanilla only blurs when its own
			// menu-blur option is on; Aurora asks for it explicitly so the
			// window keeps its frosted look on every setup.
			graphics.blurBeforeThisStratum();
		} else {
			super.renderBackground(graphics, mouseX, mouseY, partialTick);
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		float delta = frameDelta();
		open = Math.min(1.0F, open + delta / MenuTheme.OPEN_SECONDS);
		openEase = 1.0F - (1.0F - open) * (1.0F - open) * (1.0F - open) * (1.0F - open) * (1.0F - open);
		layout();

		graphics.fill(0, 0, width, height, MenuTheme.WINDOW_VEIL);
		drawWindow(graphics);
		drawHeader(graphics);
		drawTabs(graphics, mouseX, mouseY);
		drawContent(graphics, mouseX, mouseY, delta);
		drawFooter(graphics, mouseX, mouseY, delta);

		if (picker != null) {
			picker.render(graphics, mouseX, mouseY);
		}
	}

	private void drawWindow(GuiGraphics graphics) {
		Draw.roundedRect(graphics, panelX + 2, panelY + 4, panelWidth, panelHeight,
			MenuTheme.RADIUS_WINDOW, MenuTheme.WINDOW_SHADOW);
		Draw.roundedRect(graphics, panelX, panelY, panelWidth, panelHeight,
			MenuTheme.RADIUS_WINDOW, MenuTheme.WINDOW_BORDER);
		Draw.roundedGradient(graphics, panelX + 1, panelY + 1, panelWidth - 2, panelHeight - 2,
			MenuTheme.RADIUS_WINDOW - 1, MenuTheme.WINDOW_TOP, MenuTheme.WINDOW_BOTTOM);

		int dividerY = panelY + headerHeight;
		graphics.fill(panelX + 1, dividerY, panelX + panelWidth - 1, dividerY + 1, MenuTheme.WINDOW_DIVIDER);

		int footerY = panelY + panelHeight - footerHeight;
		graphics.fill(panelX + 1, footerY, panelX + panelWidth - 1, footerY + 1, MenuTheme.WINDOW_DIVIDER);
		graphics.fill(panelX + sidebarWidth, dividerY, panelX + sidebarWidth + 1, footerY,
			MenuTheme.WINDOW_DIVIDER);
	}

	private void drawHeader(GuiGraphics graphics) {
		Font font = MenuFont.regular();
		int markSize = Math.min(20, headerHeight - 16);
		int markY = panelY + (headerHeight - markSize) / 2;

		Logo.render(graphics, panelX + 16, markY, markSize);
		Draw.spacedString(graphics, MenuFont.bold(), titleGlyphs, panelX + 16 + markSize + 8,
			panelY + (headerHeight - MenuFont.bold().lineHeight) / 2, MenuTheme.TEXT_ON_DARK, 2, false);

		int hintWidth = font.width("ESC");
		graphics.drawString(font, "ESC", panelX + panelWidth - 16 - hintWidth,
			panelY + (headerHeight - font.lineHeight) / 2, MenuTheme.MUTED, false);
	}

	private void drawTabs(GuiGraphics graphics, int mouseX, int mouseY) {
		Font font = MenuFont.regular();

		for (int index = 0; index < tabs.size(); index++) {
			Tab tab = tabs.get(index);
			boolean active = index == activeTab;
			boolean hovered = mouseX >= tab.x && mouseX < tab.x + tab.width
				&& mouseY >= tab.y && mouseY < tab.y + tab.height;

			if (active) {
				Draw.roundedRect(graphics, tab.x, tab.y, tab.width, tab.height, 12, MenuTheme.PANEL_TOP);
			} else if (hovered) {
				Draw.roundedRect(graphics, tab.x, tab.y, tab.width, tab.height, 12, MenuTheme.TAB_HOVER);
			}

			int color = active ? MenuTheme.TEXT : hovered ? MenuTheme.TEXT_ON_DARK : MenuTheme.TAB_TEXT;
			String label = Draw.trim(font, tab.label, tab.width - 24);
			graphics.drawString(font, label, tab.x + 12,
				tab.y + (tab.height - font.lineHeight) / 2, color, false);
		}
	}

	private void drawContent(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		Tab tab = tabs.get(activeTab);
		int localMouseY = mouseX >= contentX && mouseX < contentX + contentWidth
			&& mouseY >= contentY && mouseY < contentY + contentHeight ? mouseY : -10_000;

		graphics.enableScissor(contentX, contentY, contentX + contentWidth, contentY + contentHeight);

		for (MenuWidget widget : tab.widgets) {
			if (widget.y + widget.height < contentY || widget.y > contentY + contentHeight) {
				continue;
			}

			widget.render(graphics, mouseX, localMouseY, delta);
		}

		graphics.disableScissor();
		drawScrollbar(graphics, tab);
	}

	private void drawScrollbar(GuiGraphics graphics, Tab tab) {
		if (tab.maxScroll <= 0.0F) {
			return;
		}

		int trackX = contentX + contentWidth + 5;
		int thumbHeight = Math.max(20, (int) (contentHeight * (float) contentHeight
			/ (contentHeight + tab.maxScroll)));
		int travel = Math.max(0, contentHeight - thumbHeight);
		int thumbY = contentY + (int) (travel * (tab.scroll / tab.maxScroll));

		graphics.fill(trackX, contentY, trackX + 2, contentY + contentHeight, MenuTheme.SCROLL_TRACK);
		Draw.roundedRect(graphics, trackX, thumbY, 2, thumbHeight, 1, MenuTheme.SCROLL_THUMB);
	}

	private void drawFooter(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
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

		if (button == 0) {
			for (int index = 0; index < tabs.size(); index++) {
				Tab tab = tabs.get(index);

				if (mouseX >= tab.x && mouseX < tab.x + tab.width
					&& mouseY >= tab.y && mouseY < tab.y + tab.height) {
					activeTab = index;
					UiSound.click();
					return true;
				}
			}

			if (resetButton.mouseClicked(mouseX, mouseY, button)) {
				return true;
			}

			if (doneButton.mouseClicked(mouseX, mouseY, button)) {
				return true;
			}

			if (mouseX >= contentX && mouseX < contentX + contentWidth
				&& mouseY >= contentY && mouseY < contentY + contentHeight) {
				for (MenuWidget widget : tabs.get(activeTab).widgets) {
					if (widget.y + widget.height < contentY || widget.y > contentY + contentHeight) {
						continue;
					}

					if (widget.mouseClicked(mouseX, mouseY, button)) {
						return true;
					}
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

		for (MenuWidget widget : tabs.get(activeTab).widgets) {
			widget.mouseDragged(mouseX, mouseY);
		}

		return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		if (picker != null) {
			picker.mouseReleased(mouseX, mouseY);
		}

		for (MenuWidget widget : tabs.get(activeTab).widgets) {
			widget.mouseReleased(mouseX, mouseY);
		}

		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (picker != null) {
			return true;
		}

		layout();
		Tab tab = tabs.get(activeTab);

		if (tab.maxScroll > 0.0F && mouseX >= contentX && mouseX < contentX + contentWidth
			&& mouseY >= contentY && mouseY < contentY + contentHeight) {
			tab.scroll = Math.max(0.0F, Math.min(tab.maxScroll, tab.scroll - (float) scrollY * 30.0F));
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

		return super.keyPressed(keyCode, scanCode, modifiers);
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

	// ---------------------------------------------------------------- types

	private static final class Tab {
		private final String label;
		private final List<MenuWidget> widgets = new ArrayList<>();
		private float contentHeight;
		private float scroll;
		private float maxScroll;
		private int x;
		private int y;
		private int width;
		private int height;

		private Tab(String labelKey) {
			this.label = Component.translatable(labelKey).getString();
		}
	}

	private final class TabBuilder {
		private final Tab tab;
		private float cursor;

		private TabBuilder(String labelKey) {
			this.tab = new Tab(labelKey);
			tabs.add(this.tab);
		}

		private TabBuilder feature(String labelKey, String featureId) {
			return toggle(labelKey,
				() -> aurora.features().isEnabled(featureId),
				value -> aurora.features().setEnabled(featureId, value));
		}

		private TabBuilder toggle(String labelKey, BooleanSupplier getter, Consumer<Boolean> setter) {
			return add(new ToggleRow(labelKey, getter, setter), ROW_HEIGHT);
		}

		private <T> TabBuilder choice(String labelKey, List<ChoiceRow.Choice<T>> choices,
				Supplier<T> getter, Consumer<T> setter) {
			return add(new ChoiceRow<>(labelKey, choices, getter, setter), CHOICE_HEIGHT);
		}

		private TabBuilder color(String labelKey, IntSupplier getter, IntConsumer setter) {
			return add(new ColorRow(labelKey, getter, setter, AuroraMenuScreen.this::openPicker), ROW_HEIGHT);
		}

		private TabBuilder slider(String labelKey, double minimum, double maximum, double step,
				DoubleSupplier getter, DoubleConsumer setter, Function<Double, String> format) {
			return add(new SliderRow(labelKey, minimum, maximum, step, getter, setter, format),
				SLIDER_HEIGHT);
		}

		private TabBuilder info(String labelKey, String value) {
			return add(new InfoRow(labelKey, value), INFO_HEIGHT);
		}

		private TabBuilder subheader(String labelKey) {
			return add(new SubheaderRow(labelKey), SUBHEADER_HEIGHT);
		}

		private TabBuilder chipPair(ChipToggle left, ChipToggle right) {
			left.setBaseY(cursor);
			left.setBaseHeight(CHIP_HEIGHT);
			left.setBaseBox(0.0F, right == null ? 1.0F : CHIP_WIDTH);
			tab.widgets.add(left);

			if (right != null) {
				right.setBaseY(cursor);
				right.setBaseHeight(CHIP_HEIGHT);
				right.setBaseBox(CHIP_OFFSET, CHIP_WIDTH);
				tab.widgets.add(right);
			}

			cursor += CHIP_HEIGHT + ROW_GAP;
			return this;
		}

		private TabBuilder add(MenuWidget widget, int height) {
			widget.setBaseY(cursor);
			widget.setBaseHeight(height);
			tab.widgets.add(widget);
			cursor += height + ROW_GAP;
			return this;
		}

		private void finish() {
			tab.contentHeight = Math.max(0.0F, cursor - ROW_GAP);
		}
	}
}
