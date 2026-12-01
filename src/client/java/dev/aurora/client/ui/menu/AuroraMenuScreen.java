package dev.aurora.client.ui.menu;

import dev.aurora.Aurora;
import dev.aurora.client.AuroraClient;
import dev.aurora.client.config.AuroraConfig;
import dev.aurora.client.feature.FeatureIds;
import dev.aurora.client.hud.ArmorHudFeature;
import dev.aurora.client.hud.DeathCoordsFeature;
import dev.aurora.client.hud.EffectsHudFeature;
import dev.aurora.client.hud.HudRow;
import dev.aurora.client.hud.KeystrokesFeature;
import dev.aurora.client.hud.StatsHudFeature;
import dev.aurora.client.hud.TargetHudFeature;
import dev.aurora.client.hud.WatermarkFeature;
import dev.aurora.client.marker.WaypointsFeature;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.Util;
import org.joml.Matrix3x2fStack;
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
	private static final int ROW_HEIGHT = 20;
	private static final int SLIDER_HEIGHT = 26;
	private static final int CHOICE_HEIGHT = 22;
	private static final int CHIP_HEIGHT = 18;
	private static final int INFO_HEIGHT = 18;
	private static final int BUTTON_HEIGHT = 24;
	private static final int SUBHEADER_HEIGHT = 16;
	private static final int CARD_GAP = 8;

	private static final int WINDOW_MAX_WIDTH = 720;
	private static final int WINDOW_MAX_HEIGHT = 440;
	private static final int WINDOW_MIN_WIDTH = 300;
	private static final int WINDOW_MIN_HEIGHT = 200;
	/** Share of the GUI the window tries to cover before the caps apply. */
	private static final float WINDOW_WIDTH_FRACTION = 0.56F;
	private static final float WINDOW_HEIGHT_FRACTION = 0.62F;
	private static final int TAB_GAP = 2;
	private static final int TAB_MIN_HEIGHT = 18;
	private static final int TAB_MAX_HEIGHT = 32;
	private static final int RAIL_TOP = 46;
	private static final int RAIL_BOTTOM = 26;
	private static final int HAMBURGER = 20;
	private static final int HEADER_HEIGHT = 40;
	private static final int FOOTER_HEIGHT = 36;
	private static final int CONTENT_INSET = 12;
	private static final int SCROLL_GUTTER = 8;
	/** How far the list travels while the window opens and on a tab change. */
	private static final int CONTENT_LIFT = 8;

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

	private static final List<ChoiceRow.Choice<AuroraConfig.SwingPreset>> SWING_CHOICES = List.of(
		new ChoiceRow.Choice<>(AuroraConfig.SwingPreset.VANILLA, "swing.aurora.vanilla"),
		new ChoiceRow.Choice<>(AuroraConfig.SwingPreset.SMOOTH, "swing.aurora.smooth"),
		new ChoiceRow.Choice<>(AuroraConfig.SwingPreset.SWIPE, "swing.aurora.swipe"),
		new ChoiceRow.Choice<>(AuroraConfig.SwingPreset.SPIN, "swing.aurora.spin")
	);

	private static final List<ChoiceRow.Choice<AuroraConfig.HighlighterStyle>> HIGHLIGHTER_CHOICES = List.of(
		new ChoiceRow.Choice<>(AuroraConfig.HighlighterStyle.FILL, "highlighter.aurora.fill"),
		new ChoiceRow.Choice<>(AuroraConfig.HighlighterStyle.GLOW, "highlighter.aurora.glow"),
		new ChoiceRow.Choice<>(AuroraConfig.HighlighterStyle.GRADIENT, "highlighter.aurora.gradient")
	);

	private static final List<ChoiceRow.Choice<AuroraConfig.TargetHudPlacement>> TARGET_CHOICES = List.of(
		new ChoiceRow.Choice<>(AuroraConfig.TargetHudPlacement.ABOVE_HEAD, "target.aurora.above_head"),
		new ChoiceRow.Choice<>(AuroraConfig.TargetHudPlacement.SCREEN, "target.aurora.screen")
	);

	private static final List<ChoiceRow.Choice<MenuScalePreset>> SCALE_CHOICES = List.of(
		new ChoiceRow.Choice<>(MenuScalePreset.COMPACT, "option.aurora.menu_scale.70"),
		new ChoiceRow.Choice<>(MenuScalePreset.SMALL, "option.aurora.menu_scale.80"),
		new ChoiceRow.Choice<>(MenuScalePreset.MEDIUM, "option.aurora.menu_scale.90"),
		new ChoiceRow.Choice<>(MenuScalePreset.FULL, "option.aurora.menu_scale.100"),
		new ChoiceRow.Choice<>(MenuScalePreset.LARGE, "option.aurora.menu_scale.110"),
		new ChoiceRow.Choice<>(MenuScalePreset.EXTRA_LARGE, "option.aurora.menu_scale.120"),
		new ChoiceRow.Choice<>(MenuScalePreset.MAXIMUM, "option.aurora.menu_scale.130")
	);

	/**
	 * Coarse steps for the menu zoom.
	 *
	 * <p>A row of presets rather than a slider: dragging a slider changes the
	 * scale, which moves every pixel under the cursor including the slider
	 * itself, so the thumb would chase the mouse. A preset is applied on click
	 * and the row is a stable target afterwards. The config keeps the exact
	 * float, so a hand-edited value still works and {@link #nearest} shows the
	 * closest step.</p>
	 */
	private enum MenuScalePreset {
		COMPACT(0.7F),
		SMALL(0.8F),
		MEDIUM(0.9F),
		FULL(1.0F),
		LARGE(1.1F),
		EXTRA_LARGE(1.2F),
		MAXIMUM(1.3F);

		/** Cached because {@code values()} clones the array on every call. */
		private static final MenuScalePreset[] ALL = values();

		private final float scale;

		MenuScalePreset(float scale) {
			this.scale = scale;
		}

		private static MenuScalePreset nearest(float scale) {
			MenuScalePreset closest = MEDIUM;
			float distance = Float.MAX_VALUE;

			for (MenuScalePreset preset : ALL) {
				float current = Math.abs(preset.scale - scale);

				if (current < distance) {
					distance = current;
					closest = preset;
				}
			}

			return closest;
		}
	}

	private final Screen parent;
	private final AuroraClient aurora = AuroraClient.get();
	private final List<Tab> tabs = new ArrayList<>();
	/**
	 * Pseudo-tab that holds the filtered rows. It never appears in the rail;
	 * layout, scroll and input just treat it as the active view while a query is
	 * present, so the search needs no second renderer.
	 */
	private final Tab searchTab = new Tab("menu.aurora.search");
	private final InfoRow searchEmptyRow = new InfoRow("menu.aurora.search.empty", "");

	private MenuButton resetButton;
	private MenuButton doneButton;
	private ColorPickerPopup picker;
	private MenuPopover popover;

	private float open;
	private float openEase;
	private float veil;
	/** 0..1 wake amount for the scrollbar, see {@link #drawScrollbar}. */
	private float scrollWake;
	/** 0..1 settle amount for the list after a tab change. */
	private float contentSettle = 1.0F;
	/** +1 when the new tab is further down the rail, -1 when it is above. */
	private int contentDirection = 1;
	private String buildTag = "";
	private long lastFrameNanos;
	private int activeTab;
	/** Raw query; empty means the normal tab is shown. */
	private String searchQuery = "";
	private int searchHits;
	private String searchPlaceholder = "";
	private float searchHover;
	private int searchFieldX;
	private int searchFieldY;
	private int searchFieldWidth;
	private int searchFieldHeight;
	private boolean searchFieldVisible;
	private int hamburgerX;
	private int hamburgerY;
	private float hamburgerHover;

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
	private int paneX;
	private int paneY;
	private int paneWidth;
	private int paneHeight;
	/**
	 * Uniform zoom of the window. Layout stays in GUI pixels; this only scales
	 * the pose around the screen centre, so text, cards and hit targets shrink
	 * together. Cached from the config in {@link #layout()}.
	 */
	private float menuScale = 1.0F;

	public AuroraMenuScreen(Screen parent) {
		super(Component.translatable("menu.aurora.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		super.init();
		open = 0.0F;
		openEase = 0.0F;
		veil = 0.0F;
		scrollWake = 0.0F;
		contentSettle = 1.0F;
		contentDirection = 1;
		lastFrameNanos = 0L;
		activeTab = 0;
		picker = null;
		popover = null;

		searchPlaceholder = text("menu.aurora.search");
		buildTag = "v" + modVersion();
		resetButton = new MenuButton("menu.aurora.reset", false, this::resetDefaults);
		doneButton = new MenuButton("menu.aurora.done", true, this::onClose);
		rebuildTabs();
		searchQuery = "";
		searchTab.widgets.clear();
		searchTab.contentHeight = 0.0F;
		searchTab.scroll = 0.0F;
		searchTab.scrollTarget = 0.0F;
		searchTab.maxScroll = 0.0F;
		searchEmptyRow.setBaseHeight(INFO_HEIGHT);
	}

	private AuroraConfig config() {
		return aurora.configManager().config();
	}

	private void save() {
		aurora.configManager().saveDebounced();
	}

	/** Empties the waypoint list from the Clear row and drops the cached beams. */
	private void clearWaypoints() {
		config().markers.waypoints.clear();
		WaypointsFeature feature = AuroraClient.waypointsOrNull();

		if (feature != null) {
			feature.clearState();
		}

		save();

		Minecraft minecraft = Minecraft.getInstance();

		if (minecraft.player != null) {
			minecraft.player.displayClientMessage(Component.translatable("message.aurora.waypoints_cleared"), true);
		}
	}

	// ---------------------------------------------------------------- layout

	private void layout() {
		AuroraConfig.Ui ui = config().ui;
		menuScale = ui != null && Float.isFinite(ui.menuScale)
			? Math.max(AuroraConfig.MENU_SCALE_MIN, Math.min(AuroraConfig.MENU_SCALE_MAX, ui.menuScale))
			: 1.0F;

		int margin = Math.max(8, Math.min(18, Math.min(width, height) / 28));
		int availableWidth = Math.max(1, width - margin * 2);
		int availableHeight = Math.max(1, height - margin * 2);

		// A share of the GUI keeps the window the same *relative* size at every
		// resolution; the caps stop it from becoming a page on a 4K display and
		// the floor keeps a card readable at GUI scale 4 on a small window.
		panelWidth = Math.min(availableWidth,
			clamp(Math.round(width * WINDOW_WIDTH_FRACTION), WINDOW_MIN_WIDTH, WINDOW_MAX_WIDTH));
		panelHeight = Math.min(availableHeight,
			clamp(Math.round(height * WINDOW_HEIGHT_FRACTION), WINDOW_MIN_HEIGHT, WINDOW_MAX_HEIGHT));
		panelWidth = Math.max(1, panelWidth);
		panelHeight = Math.max(1, panelHeight);

		// A high zoom on a small GUI could push the window past the screen
		// edge. Cap the effective zoom by what still fits, with a hair of
		// margin for the shadow.
		float fit = Math.min((width - 2.0F) / panelWidth, (height - 2.0F) / panelHeight);
		menuScale = Math.min(menuScale, Math.max(0.1F, fit));

		panelX = (width - panelWidth) / 2;
		panelY = (height - panelHeight) / 2;

		sidebarWidth = Math.min(168, Math.max(96, Math.round(panelWidth * 0.32F)));
		// The rail yields to the content when the window is very narrow: a rail
		// that eats the cards is worse than a compact rail.
		sidebarWidth = Math.min(sidebarWidth, Math.max(48, panelWidth - 160));

		// The content is a well inset into the window. That gives the two panes
		// a seam without needing a per-corner radius primitive.
		paneX = panelX + sidebarWidth + 4;
		paneY = panelY + 4;
		paneWidth = Math.max(1, panelWidth - sidebarWidth - 8);
		paneHeight = Math.max(1, panelHeight - 8);

		headerHeight = Math.min(HEADER_HEIGHT, Math.max(30, paneHeight / 6));
		footerHeight = Math.min(FOOTER_HEIGHT, Math.max(28, paneHeight / 9));
		contentX = paneX + CONTENT_INSET;
		contentY = paneY + headerHeight;
		contentWidth = Math.max(1, paneWidth - CONTENT_INSET * 2 - SCROLL_GUTTER);
		contentHeight = Math.max(1, paneHeight - headerHeight - footerHeight);

		hamburgerX = panelX + 12;
		hamburgerY = panelY + 12;
		int searchX = hamburgerX + HAMBURGER + 8;
		int searchRight = panelX + sidebarWidth - 10;
		searchFieldX = searchX;
		searchFieldY = hamburgerY + 1;
		searchFieldHeight = HAMBURGER - 2;
		searchFieldWidth = Math.max(0, searchRight - searchX);
		// Below this the query would be unreadable; the rail keeps the button.
		searchFieldVisible = searchFieldWidth >= 48;

		int tabTop = panelY + RAIL_TOP;
		int tabBottom = panelY + panelHeight - RAIL_BOTTOM;
		int tabSpace = Math.max(1, tabBottom - tabTop);
		int tabGap = tabSpace < 120 ? 1 : TAB_GAP;
		int tabHeight = Math.max(12, Math.min(TAB_MAX_HEIGHT,
			(tabSpace - tabGap * (tabs.size() - 1)) / Math.max(1, tabs.size())));
		int tabX = panelX + 8;
		int tabWidth = Math.max(1, sidebarWidth - 16);
		int tabY = tabTop;

		for (Tab tab : tabs) {
			tab.x = tabX;
			tab.y = tabY;
			tab.width = tabWidth;
			tab.height = tabHeight;
			tabY += tabHeight + tabGap;
		}

		Tab tab = activeView();
		float total = measure(tab);
		tab.maxScroll = Math.max(0.0F, total - contentHeight);
		tab.scroll = Math.max(0.0F, Math.min(tab.maxScroll, tab.scroll));
		tab.scrollTarget = Math.max(0.0F, Math.min(tab.maxScroll, tab.scrollTarget));

		float lift = -(1.0F - openEase) * CONTENT_LIFT;
		// A tab change nudges the list in from the side of the rail it came
		// from, so the switch reads as movement instead of a cut.
		float nudge = (1.0F - contentSettle) * CONTENT_LIFT * contentDirection;
		placeWidgets(tab, contentY - tab.scroll + lift + nudge);

		int buttonY = paneY + paneHeight - footerHeight + (footerHeight - BUTTON_HEIGHT) / 2;
		resetButton.place(contentX, buttonY, 84, BUTTON_HEIGHT);
		doneButton.place(paneX + paneWidth - CONTENT_INSET - 96, buttonY, 96, BUTTON_HEIGHT);
	}

	/** Total column height of {@code tab}; card heights change while they animate. */
	private float measure(Tab tab) {
		float total = 0.0F;

		for (int index = 0; index < tab.widgets.size(); index++) {
			if (index > 0) {
				total += gapBefore(tab, index);
			}

			total += widgetHeight(tab.widgets.get(index));
		}

		return Math.max(0.0F, total);
	}

	private int widgetHeight(MenuWidget widget) {
		if (widget instanceof FeatureCard card) {
			return card.heightFor(contentWidth);
		}

		return Math.round(widget.baseHeight());
	}

	/** Places the rows of {@code tab} with a running cursor, so cards re-flow. */
	private void placeWidgets(Tab tab, float top) {
		float cursor = top;

		for (int index = 0; index < tab.widgets.size(); index++) {
			MenuWidget widget = tab.widgets.get(index);

			if (index > 0) {
				cursor += gapBefore(tab, index);
			}

			int height = widgetHeight(widget);
			widget.place(contentX, Math.round(cursor), contentWidth, height);

			if (widget instanceof FeatureCard card) {
				card.placeChildren();
			}

			String parent = widget.parentFeature();
			widget.setInteractive((parent == null || aurora.features().isEnabled(parent)) && widget.conditionHolds());
			cursor += height;
		}
	}

	/**
	 * Rows that form one settings group sit flush, so the group can share a
	 * single card surface; everything else keeps the normal card rhythm.
	 */
	private static int gapBefore(Tab tab, int index) {
		return isGroupRow(tab.widgets.get(index - 1)) && isGroupRow(tab.widgets.get(index)) ? 0 : CARD_GAP;
	}

	/**
	 * A plain setting row that belongs to a section group rather than to a
	 * feature card. Chips and info lines paint their own shapes, so they stay
	 * out of the group surface.
	 */
	private static boolean isGroupRow(MenuWidget widget) {
		return widget instanceof SliderRow || widget instanceof ChoiceRow || widget instanceof ColorRow
			|| widget instanceof ToggleRow || widget instanceof ActionRow;
	}

	/** One open card per tab: opening a card closes the rest of its view. */
	private void collapseSiblings(Tab view, FeatureCard opened) {
		for (MenuWidget widget : view.widgets) {
			if (widget instanceof FeatureCard card && card != opened) {
				card.setExpanded(false);
			}
		}
	}

	private static int clamp(int value, int minimum, int maximum) {
		return Math.max(minimum, Math.min(maximum, value));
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
			.subheader("menu.aurora.section.custom_crosshair")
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
				})
			.subheader("menu.aurora.section.vanilla_crosshair")
			.slider("option.aurora.vanilla_crosshair_scale", 0.5D, 3.0D, 0.05D,
				() -> config().hud.vanillaCrosshairScale,
				value -> {
					config().hud.vanillaCrosshairScale = (float) value;
					save();
				},
				value -> String.format(Locale.ROOT, "%.2fx", value))
			.enabledWhen(() -> !aurora.features().isEnabled(FeatureIds.CUSTOM_CROSSHAIR));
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

		hud.subheader("menu.aurora.section.hud_layout")
			.action("option.aurora.hud_editor", this::openHudEditor)
			.subheader("menu.aurora.section.hud_modules")
			.feature("feature.aurora.watermark", WatermarkFeature.ID)
			.feature("feature.aurora.effects_hud", EffectsHudFeature.ID)
			.feature("feature.aurora.armor_hud", ArmorHudFeature.ID)
			.feature("feature.aurora.death_coords", DeathCoordsFeature.ID)
			.feature("feature.aurora.stats_hud", StatsHudFeature.ID)
			.color("option.aurora.stats_color",
				() -> config().hudModules.statsColor,
				value -> {
					config().hudModules.statsColor = value;
					save();
				})
			.toggle("option.aurora.stats_fps",
				() -> config().hudModules.statsShowFps,
				value -> {
					config().hudModules.statsShowFps = value;
					save();
				})
			.toggle("option.aurora.stats_ping",
				() -> config().hudModules.statsShowPing,
				value -> {
					config().hudModules.statsShowPing = value;
					save();
				})
			.toggle("option.aurora.stats_coords",
				() -> config().hudModules.statsShowCoords,
				value -> {
					config().hudModules.statsShowCoords = value;
					save();
				})
			.toggle("option.aurora.stats_direction",
				() -> config().hudModules.statsShowDirection,
				value -> {
					config().hudModules.statsShowDirection = value;
					save();
				})
			.feature("feature.aurora.keystrokes", KeystrokesFeature.ID)
			.color("option.aurora.keystrokes_color",
				() -> config().hudModules.keystrokesColor,
				value -> {
					config().hudModules.keystrokesColor = value;
					save();
				})
			.toggle("option.aurora.keystrokes_cps",
				() -> config().hudModules.keystrokesShowCps,
				value -> {
					config().hudModules.keystrokesShowCps = value;
					save();
				})
			.toggle("option.aurora.keystrokes_space",
				() -> config().hudModules.keystrokesShowSpace,
				value -> {
					config().hudModules.keystrokesShowSpace = value;
					save();
				})
			.feature("feature.aurora.target_hud", FeatureIds.TARGET_HUD)
			.color("option.aurora.target_color",
				() -> config().hudModules.targetColor,
				value -> {
					config().hudModules.targetColor = value;
					save();
				})
			.choice("option.aurora.target_placement", TARGET_CHOICES,
				() -> config().hudModules.targetHudPlacement,
				value -> {
					config().hudModules.targetHudPlacement = value;
					save();
				})
			.subheader("menu.aurora.section.highlighter")
			.feature("feature.aurora.highlighter", FeatureIds.HIGHLIGHTER)
			.choice("option.aurora.highlighter_style", HIGHLIGHTER_CHOICES,
				() -> config().highlighter.style,
				value -> {
					config().highlighter.style = value;
					save();
				})
			.slider("option.aurora.highlighter_opacity", 0.05D, 1.0D, 0.05D,
				() -> config().highlighter.opacity,
				value -> {
					config().highlighter.opacity = (float) value;
					save();
				},
				value -> Math.round(value * 100.0D) + "%")
			.color("option.aurora.highlighter_gradient",
				() -> config().highlighter.gradientColor,
				value -> {
					config().highlighter.gradientColor = value;
					save();
				})
			.enabledWhen(() -> config().highlighter.style == AuroraConfig.HighlighterStyle.GRADIENT)
			.color("option.aurora.highlighter_enchanted",
				() -> config().highlighter.enchantedColor,
				value -> {
					config().highlighter.enchantedColor = value;
					save();
				})
			.color("option.aurora.highlighter_totem",
				() -> config().highlighter.totemColor,
				value -> {
					config().highlighter.totemColor = value;
					save();
				})
			.color("option.aurora.highlighter_potion",
				() -> config().highlighter.potionColor,
				value -> {
					config().highlighter.potionColor = value;
					save();
				})
			.color("option.aurora.highlighter_golden_apple",
				() -> config().highlighter.goldenAppleColor,
				value -> {
					config().highlighter.goldenAppleColor = value;
					save();
				})
			.color("option.aurora.highlighter_ender_pearl",
				() -> config().highlighter.enderPearlColor,
				value -> {
					config().highlighter.enderPearlColor = value;
					save();
				})
			.color("option.aurora.highlighter_shulker",
				() -> config().highlighter.shulkerColor,
				value -> {
					config().highlighter.shulkerColor = value;
					save();
				})
			.color("option.aurora.highlighter_firework",
				() -> config().highlighter.fireworkColor,
				value -> {
					config().highlighter.fireworkColor = value;
					save();
				})
			.color("option.aurora.highlighter_elytra",
				() -> config().highlighter.elytraColor,
				value -> {
					config().highlighter.elytraColor = value;
					save();
				});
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
				value -> String.format(Locale.ROOT, "%.2f:1", value))
			.enabledWhen(() -> config().visuals.aspectRatio == AuroraConfig.AspectRatioPreset.CUSTOM);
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
			.enabledWhen(() -> config().visuals.timePreset == AuroraConfig.TimePreset.CUSTOM)
			.feature("feature.aurora.clear_weather", FeatureIds.CLEAR_WEATHER)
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
			.feature("feature.aurora.dawn_fog", FeatureIds.DAWN_FOG)
			.color("option.aurora.dawn_fog_color",
				() -> config().visuals.dawnFogColor,
				value -> {
					config().visuals.dawnFogColor = value;
					save();
				})
			.slider("option.aurora.dawn_fog_strength", 0.0D, 1.0D, 0.05D,
				() -> config().visuals.dawnFogStrength,
				value -> {
					config().visuals.dawnFogStrength = (float) value;
					save();
				},
				value -> Math.round(value * 100.0D) + "%")
			.feature("feature.aurora.sky_tint", FeatureIds.SKY_TINT)
			.color("option.aurora.sky_tint_color",
				() -> config().visuals.skyTintColor,
				value -> {
					config().visuals.skyTintColor = value;
					save();
				})
			.color("option.aurora.cloud_tint_color",
				() -> config().visuals.cloudTintColor,
				value -> {
					config().visuals.cloudTintColor = value;
					save();
				})
			.slider("option.aurora.sky_tint_strength", 0.0D, 1.0D, 0.05D,
				() -> config().visuals.skyTintStrength,
				value -> {
					config().visuals.skyTintStrength = (float) value;
					save();
				},
				value -> Math.round(value * 100.0D) + "%")
			.feature("feature.aurora.block_outline", FeatureIds.BLOCK_OUTLINE)
			.color("option.aurora.block_outline_color",
				() -> config().visuals.blockOutlineColor,
				value -> {
					config().visuals.blockOutlineColor = value;
					save();
				})
			.slider("option.aurora.block_outline_opacity", 0.05D, 1.0D, 0.05D,
				() -> config().visuals.blockOutlineOpacity,
				value -> {
					config().visuals.blockOutlineOpacity = (float) value;
					save();
				},
				value -> Math.round(value * 100.0D) + "%")
			.slider("option.aurora.block_outline_thickness", 1.0D, 6.0D, 0.5D,
				() -> config().visuals.blockOutlineThickness,
				value -> {
					config().visuals.blockOutlineThickness = (float) value;
					save();
				},
				value -> String.format(Locale.ROOT, "%.1f px", value))
			.toggle("option.aurora.block_outline_smooth",
				() -> config().visuals.blockOutlineSmooth,
				value -> {
					config().visuals.blockOutlineSmooth = value;
					save();
				})
			.feature("feature.aurora.block_overlay", FeatureIds.BLOCK_OVERLAY)
			.color("option.aurora.block_overlay_color",
				() -> config().visuals.blockOverlayColor,
				value -> {
					config().visuals.blockOverlayColor = value;
					save();
				})
			.slider("option.aurora.block_overlay_opacity", 0.05D, 1.0D, 0.05D,
				() -> config().visuals.blockOverlayOpacity,
				value -> {
					config().visuals.blockOverlayOpacity = (float) value;
					save();
				},
				value -> Math.round(value * 100.0D) + "%")
			.feature("feature.aurora.item_physic", FeatureIds.ITEM_PHYSIC)
			.subheader("menu.aurora.section.atmosphere")
			.feature("feature.aurora.aurora_band", FeatureIds.AURORA_BAND)
			.slider("option.aurora.aurora_strength", 0.0D, 1.0D, 0.05D,
				() -> config().atmosphere.auroraStrength,
				value -> {
					config().atmosphere.auroraStrength = (float) value;
					save();
				},
				value -> Math.round(value * 100.0D) + "%")
			.slider("option.aurora.aurora_elevation", 5.0D, 85.0D, 1.0D,
				() -> config().atmosphere.auroraElevation,
				value -> {
					config().atmosphere.auroraElevation = (int) Math.round(value);
					save();
				},
				value -> Math.round(value) + "°")
			.color("option.aurora.aurora_low_color",
				() -> config().atmosphere.auroraLowColor,
				value -> {
					config().atmosphere.auroraLowColor = value;
					save();
				})
			.color("option.aurora.aurora_high_color",
				() -> config().atmosphere.auroraHighColor,
				value -> {
					config().atmosphere.auroraHighColor = value;
					save();
				})
			.subheader("menu.aurora.section.effects")
			.feature("feature.aurora.jump_circle", FeatureIds.JUMP_CIRCLE)
			.color("option.aurora.jump_circle_color",
				() -> config().visuals.jumpCircleColor,
				value -> {
					config().visuals.jumpCircleColor = value;
					save();
				})
			.slider("option.aurora.jump_circle_radius", 0.5D, 2.0D, 0.05D,
				() -> config().visuals.jumpCircleRadius,
				value -> {
					config().visuals.jumpCircleRadius = (float) value;
					save();
				},
				value -> String.format(Locale.ROOT, "%.2fx", value))
			.feature("feature.aurora.china_hat", FeatureIds.CHINA_HAT)
			.color("option.aurora.china_hat_color",
				() -> config().visuals.chinaHatColor,
				value -> {
					config().visuals.chinaHatColor = value;
					save();
				})
			.slider("option.aurora.china_hat_size", 0.6D, 1.6D, 0.05D,
				() -> config().visuals.chinaHatSize,
				value -> {
					config().visuals.chinaHatSize = (float) value;
					save();
				},
				value -> String.format(Locale.ROOT, "%.2fx", value))
			.feature("feature.aurora.wings", FeatureIds.WINGS)
			.color("option.aurora.wings_color",
				() -> config().visuals.wingsColor,
				value -> {
					config().visuals.wingsColor = value;
					save();
				})
			.slider("option.aurora.wings_size", 0.5D, 2.0D, 0.05D,
				() -> config().visuals.wingsSize,
				value -> {
					config().visuals.wingsSize = (float) value;
					save();
				},
				value -> String.format(Locale.ROOT, "%.2fx", value))
			.subheader("menu.aurora.section.hit_color")
			.feature("feature.aurora.hit_color", FeatureIds.HIT_COLOR)
			.color("option.aurora.hit_color",
				() -> config().hitColor.color,
				value -> {
					config().hitColor.color = value;
					save();
				})
			.slider("option.aurora.hit_color_strength", 0.0D, 1.0D, 0.05D,
				() -> config().hitColor.strength,
				value -> {
					config().hitColor.strength = (float) value;
					save();
				},
				value -> Math.round(value * 100.0D) + "%")
			.toggle("option.aurora.hit_color_armor",
				() -> config().hitColor.tintArmor,
				value -> {
					config().hitColor.tintArmor = value;
					save();
				})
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
			.feature("feature.aurora.hide_potion_particles", FeatureIds.HIDE_POTION_PARTICLES)
			.feature("feature.aurora.remove_portal", FeatureIds.REMOVE_PORTAL)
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
				value -> String.format(Locale.ROOT, "%.2fx", value))
			.feature("feature.aurora.swing_animation", FeatureIds.SWING_ANIMATION)
			.choice("option.aurora.swing_preset", SWING_CHOICES,
				() -> config().visuals.swingPreset,
				value -> {
					config().visuals.swingPreset = value;
					save();
				})
			.slider("option.aurora.swing_amplitude", 0.5D, 2.0D, 0.05D,
				() -> config().visuals.swingAmplitude,
				value -> {
					config().visuals.swingAmplitude = (float) value;
					save();
				},
				value -> String.format(Locale.ROOT, "%.2fx", value))
			.slider("option.aurora.swing_speed", 0.5D, 2.0D, 0.05D,
				() -> config().visuals.swingSpeed,
				value -> {
					config().visuals.swingSpeed = (float) value;
					save();
				},
				value -> String.format(Locale.ROOT, "%.2fx", value))
			.feature("feature.aurora.hide_hand", FeatureIds.HIDE_HAND)
			.subheader("menu.aurora.section.markers")
			.feature("feature.aurora.tnt_timer", FeatureIds.TNT_TIMER)
			.color("option.aurora.tnt_color",
				() -> config().markers.tntColor,
				value -> {
					config().markers.tntColor = value;
					save();
				})
			.slider("option.aurora.tnt_distance", 8.0D, 64.0D, 1.0D,
				() -> config().markers.tntDistance,
				value -> {
					config().markers.tntDistance = (int) Math.round(value);
					save();
				},
				value -> Math.round(value) + " m")
			.toggle("option.aurora.tnt_dot",
				() -> config().markers.tntDot,
				value -> {
					config().markers.tntDot = value;
					save();
				})
			.feature("feature.aurora.waypoints", FeatureIds.WAYPOINTS)
			.color("option.aurora.waypoint_color",
				() -> config().markers.waypointColor,
				value -> {
					config().markers.waypointColor = value;
					save();
				})
			.slider("option.aurora.waypoint_height", 8.0D, 128.0D, 1.0D,
				() -> config().markers.waypointHeight,
				value -> {
					config().markers.waypointHeight = (int) Math.round(value);
					save();
				},
				value -> Math.round(value) + " m")
			.slider("option.aurora.waypoint_opacity", 0.1D, 1.0D, 0.01D,
				() -> config().markers.waypointOpacity,
				value -> {
					config().markers.waypointOpacity = (float) value;
					save();
				},
				value -> Math.round(value * 100.0D) + "%")
			.toggle("option.aurora.waypoint_labels",
				() -> config().markers.waypointLabels,
				value -> {
					config().markers.waypointLabels = value;
					save();
				})
			.action("option.aurora.waypoints_clear", this::clearWaypoints);
		visuals.finish();

		TabBuilder ui = new TabBuilder("menu.aurora.column.interface")
			.subheader("menu.aurora.section.menu")
			.choice("option.aurora.menu_scale", SCALE_CHOICES,
				() -> MenuScalePreset.nearest(config().ui.menuScale),
				value -> {
					config().ui.menuScale = value.scale;
					save();
				})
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

	// ---------------------------------------------------------------- search

	private boolean searching() {
		return !searchQuery.isEmpty();
	}

	/** The view the content column shows: the search results, or the open tab. */
	private Tab activeView() {
		return searching() ? searchTab : tabs.get(activeTab);
	}

	private void openHudEditor() {
		minecraft.setScreen(new HudEditorScreen(this));
	}

	private void setSearchQuery(String query) {
		String next = query.length() > 32 ? query.substring(0, 32) : query;

		if (next.equals(searchQuery)) {
			return;
		}

		searchQuery = next;
		rebuildSearch();
		contentSettle = 0.0F;
		contentDirection = 1;
	}

	private void clearSearch() {
		if (searchQuery.isEmpty()) {
			return;
		}

		searchQuery = "";
		rebuildSearch();
		contentSettle = 0.0F;
		contentDirection = -1;
	}

	/**
	 * Rebuilds the result list.
	 *
	 * <p>Runs on a keystroke, never per frame. A result is the live card from
	 * its normal tab, so it stays clickable and in sync with the config; in
	 * search mode a matching card is forced open with all of its children
	 * visible, which keeps the accordion out of the filtered view.</p>
	 */
	private void rebuildSearch() {
		String query = searchQuery.toLowerCase(Locale.ROOT);
		searchTab.widgets.clear();

		for (Tab tab : tabs) {
			for (MenuWidget widget : tab.widgets) {
				if (widget instanceof FeatureCard card) {
					card.clearSearchFilter();
				}
			}
		}

		if (query.isEmpty()) {
			searchHits = 0;
			searchTab.contentHeight = 0.0F;
			searchTab.scroll = 0.0F;
			searchTab.scrollTarget = 0.0F;
			searchTab.maxScroll = 0.0F;
			return;
		}

		searchTab.scroll = 0.0F;
		searchTab.scrollTarget = 0.0F;
		int hits = 0;

		for (Tab tab : tabs) {
			boolean header = true;

			for (MenuWidget widget : tab.widgets) {
				if (!widget.matches(query)) {
					continue;
				}

				if (header) {
					searchTab.widgets.add(tab.searchHeader());
					header = false;
				}

				if (widget instanceof FeatureCard card) {
					card.setSearchFilter(query);
				}

				searchTab.widgets.add(widget);
				hits++;
			}
		}

		if (hits == 0) {
			searchTab.widgets.add(searchEmptyRow);
		}

		searchHits = hits;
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
		picker.open(row.color(), row.x + row.width - 30, row.y + row.height / 2, width, height);
	}

	private void resetDefaults() {
		aurora.configManager().resetToDefaults();
		aurora.features().resetToDefaults();
		picker = null;
		popover = null;

		for (Tab tab : tabs) {
			tab.scroll = 0.0F;
			tab.scrollTarget = 0.0F;
		}

		searchTab.scroll = 0.0F;
		searchTab.scrollTarget = 0.0F;
	}

	private void togglePopover() {
		if (popover == null) {
			popover = new MenuPopover(List.of(
				new MenuPopover.Item(text("menu.aurora.menu.reload"), this::reloadConfig),
				new MenuPopover.Item(text("menu.aurora.menu.save"), () -> aurora.configManager().flush()),
				new MenuPopover.Item(text("menu.aurora.menu.folder"), this::openConfigFolder),
				new MenuPopover.Item(text("menu.aurora.menu.copy_path"), this::copyConfigPath)
			), aurora.configManager().path().toString());
		}

		popover.toggle(hamburgerX, hamburgerY + HAMBURGER + 6, panelX, panelY, panelWidth, panelHeight);
	}

	/** Disk wins: load, re-apply feature fields and states, rebuild the cards. */
	private void reloadConfig() {
		aurora.configManager().load();
		aurora.features().applyConfig();
		rebuildTabs();
		clearSearch();

		for (Tab tab : tabs) {
			tab.scroll = 0.0F;
			tab.scrollTarget = 0.0F;
		}

		UiSound.click();
	}

	private void openConfigFolder() {
		try {
			Util.getPlatform().openPath(aurora.configManager().path().getParent());
		} catch (Throwable throwable) {
			Aurora.LOGGER.error("Could not open the Aurora config folder", throwable);
		}
	}

	private void copyConfigPath() {
		if (minecraft != null) {
			minecraft.keyboardHandler.setClipboard(aurora.configManager().path().toString());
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
		// Smootherstep: the panel leaves and arrives without a visible corner
		// in the velocity, which is what makes a short entrance feel weighted
		// instead of snappy.
		openEase = open * open * open * (open * (open * 6.0F - 15.0F) + 10.0F);
		veil = Draw.approach(veil, 1.0F, 14.0F, delta);
		easeScroll(delta);
		easeContentSettle(delta);
		layout();
		Draw.resetScissor(graphics);

		// Everything the menu draws and hit-tests lives in its own unscaled
		// coordinate space; the pose below squeezes that space into the window.
		mouseX = (int) Math.round(menuX(mouseX));
		mouseY = (int) Math.round(menuY(mouseY));

		Tab current = activeView();
		boolean overContent = mouseX >= contentX && mouseX < contentX + contentWidth
			&& mouseY >= contentY && mouseY < contentY + contentHeight;
		boolean gliding = Math.abs(current.scroll - current.scrollTarget) > 0.25F;
		scrollWake = Draw.approach(scrollWake, overContent || gliding ? 1.0F : 0.0F, 9.0F, delta);

		graphics.fill(0, 0, width, height, Draw.fade(MenuTheme.WINDOW_VEIL, veil));

		// The window is a uniform zoom, not a resize: the pose scales about the
		// screen centre, where the layout already centres the panel, so every
		// metric (window, rail, cards, text) keeps its proportions.
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(width * 0.5F, height * 0.5F);
		pose.scale(menuScale);
		pose.translate(-width * 0.5F, -height * 0.5F);

		// Top-down reveal: the window unrolls from its top edge instead of
		// fading or scaling in. At full open the clip is dropped so the shadow
		// can paint past the panel.
		int revealBottom = openEase >= 0.999F ? height : panelY + Math.round(panelHeight * openEase);
		boolean clipped = Draw.pushScissor(graphics, 0, 0, width, revealBottom);
		drawWindow(graphics);
		drawRail(graphics, mouseX, mouseY, delta);
		drawContentHeader(graphics);
		drawContent(graphics, mouseX, mouseY, delta);
		drawFooter(graphics, mouseX, mouseY, delta);

		if (clipped) {
			Draw.popScissor(graphics);
		}

		if (popover != null) {
			popover.render(graphics, mouseX, mouseY, delta);
		}

		if (picker != null) {
			picker.render(graphics, mouseX, mouseY);
		}

		pose.popMatrix();
	}

	/**
	 * Screen coordinate to the menu's own coordinate space.
	 *
	 * <p>The inverse of the pose applied in {@link #render}: translate the
	 * centre back to the origin, divide by the scale, and translate back. Every
	 * mouse handler passes through this so hover, clicks and drags stay aligned
	 * at any scale.</p>
	 */
	private double menuX(double screenX) {
		return width * 0.5D + (screenX - width * 0.5D) / menuScale;
	}

	private double menuY(double screenY) {
		return height * 0.5D + (screenY - height * 0.5D) / menuScale;
	}

	/** Scroll eases towards the wheel target, so a notch glides instead of jumping. */
	private void easeScroll(float delta) {
		for (Tab tab : tabs) {
			easeScroll(tab, delta);
		}

		easeScroll(searchTab, delta);
	}

	private static void easeScroll(Tab tab, float delta) {
		tab.scroll = Draw.approach(tab.scroll, tab.scrollTarget, 24.0F, delta);

		if (Math.abs(tab.scrollTarget - tab.scroll) < 0.25F) {
			tab.scroll = tab.scrollTarget;
		}
	}

	/**
	 * Settles the list after a tab change.
	 *
	 * <p>The offset itself lives in {@code layout()} so hit testing and drawing
	 * agree; this only advances the clock.</p>
	 */
	private void easeContentSettle(float delta) {
		contentSettle = Draw.approach(contentSettle, 1.0F, 18.0F, delta);

		if (contentSettle > 0.995F) {
			contentSettle = 1.0F;
		}
	}

	private void drawWindow(GuiGraphics graphics) {
		Draw.shadow(graphics, panelX, panelY, panelWidth, panelHeight, MenuTheme.RADIUS_WINDOW, 4);
		Draw.outlined(graphics, panelX, panelY, panelWidth, panelHeight, MenuTheme.RADIUS_WINDOW,
			MenuTheme.WINDOW, MenuTheme.WINDOW_EDGE);

		// The content is a darker well inset into the window. That reads as the
		// two-pane split in the reference and avoids a per-corner radius.
		Draw.roundedRect(graphics, paneX, paneY, paneWidth, paneHeight, MenuTheme.RADIUS_PANEL,
			MenuTheme.CONTENT);

		// One highlight along the top edge reads as glass; a full gradient at
		// this size reads as a smudge.
		Draw.hairline(graphics, panelX + MenuTheme.RADIUS_WINDOW, panelY + 1,
			panelWidth - MenuTheme.RADIUS_WINDOW * 2, MenuTheme.WINDOW_INNER_LIGHT);
	}

	private void drawRail(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		Font font = MenuFont.regular();
		boolean overBurger = mouseX >= hamburgerX - 4 && mouseX < hamburgerX + HAMBURGER + 4
			&& mouseY >= hamburgerY - 4 && mouseY < hamburgerY + HAMBURGER + 4;
		hamburgerHover = Draw.approach(hamburgerHover, overBurger ? 1.0F : 0.0F, 20.0F, delta);
		int burgerInk = Draw.mix(MenuTheme.MUTED, MenuTheme.TEXT,
			Math.max(hamburgerHover, popover != null && popover.isOpen() ? 1.0F : 0.0F));

		if (overBurger || (popover != null && popover.isOpen())) {
			Draw.roundedRect(graphics, hamburgerX - 3, hamburgerY - 3, HAMBURGER + 6, HAMBURGER + 6,
				MenuTheme.RADIUS_ROW, MenuTheme.ROW_HOVER);
		}

		int barX = hamburgerX + 4;
		int barWidth = 12;

		for (int index = 0; index < 3; index++) {
			graphics.fill(barX, hamburgerY + 6 + index * 5, barX + barWidth, hamburgerY + 8 + index * 5, burgerInk);
		}

		if (searchFieldVisible) {
			drawSearchField(graphics, mouseX, mouseY, delta);
		}

		boolean filtering = searching();

		for (int index = 0; index < tabs.size(); index++) {
			Tab tab = tabs.get(index);
			boolean active = index == activeTab && !filtering;
			boolean hovered = mouseX >= tab.x && mouseX < tab.x + tab.width
				&& mouseY >= tab.y && mouseY < tab.y + tab.height;

			tab.hover = Draw.approach(tab.hover, hovered ? 1.0F : 0.0F, 20.0F, delta);

			if (active) {
				Draw.roundedRect(graphics, tab.x, tab.y, tab.width, tab.height, MenuTheme.RADIUS_ROW,
					MenuTheme.SELECTED);
			} else if (tab.hover > 0.01F) {
				Draw.roundedRect(graphics, tab.x, tab.y, tab.width, tab.height, MenuTheme.RADIUS_ROW,
					Draw.fade(MenuTheme.ROW_HOVER, tab.hover));
			}

			int badgeSize = Math.min(18, tab.height - 6);
			int badgeY = tab.y + (tab.height - badgeSize) / 2;
			int badgeX = tab.x + 5;
			Draw.roundedRect(graphics, badgeX, badgeY, badgeSize, badgeSize, MenuTheme.RADIUS_CHIP,
				active ? MenuTheme.ACCENT : MenuTheme.SEARCH);
			String badge = tab.label.isEmpty() ? "?" : tab.label.substring(0, 1).toUpperCase(Locale.ROOT);
			graphics.drawString(MenuFont.bold(), badge,
				badgeX + (badgeSize - MenuFont.bold().width(badge)) / 2,
				badgeY + (badgeSize - MenuFont.bold().lineHeight) / 2 + 1,
				active ? MenuTheme.TEXT_ON_ACCENT : MenuTheme.MUTED, false);

			int color = active ? MenuTheme.TEXT : Draw.mix(MenuTheme.MUTED, MenuTheme.TEXT_SOFT, tab.hover);

			if (filtering) {
				color = Draw.mix(color, MenuTheme.DIM, 0.5F);
			}

			String label = Draw.trim(font, tab.label, tab.width - badgeSize - 16);
			graphics.drawString(font, label, badgeX + badgeSize + 7,
				Draw.textY(font, tab.y, tab.height), color, false);
		}

		// The rail floor leaves room for the tag and the Esc hint at every
		// supported size, so they stay visible instead of blinking out at 720p.
		graphics.drawString(font, buildTag, panelX + 12, panelY + panelHeight - 18,
			MenuTheme.MUTED, false);
		String hint = "ESC";
		graphics.drawString(font, hint, panelX + sidebarWidth - 12 - font.width(hint),
			panelY + panelHeight - 18, MenuTheme.MUTED, false);
	}

	/**
	 * The rail search pill: a magnifier, the query or its placeholder. It is a
	 * filled field, unlike the old header underline, because in the rail it has
	 * to read as a destination rather than as part of the title.
	 */
	private void drawSearchField(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		Font font = MenuFont.regular();
		boolean hovered = mouseX >= searchFieldX && mouseX < searchFieldX + searchFieldWidth
			&& mouseY >= searchFieldY && mouseY < searchFieldY + searchFieldHeight;
		searchHover = Draw.approach(searchHover, hovered ? 1.0F : 0.0F, 20.0F, delta);

		int background = Draw.mix(MenuTheme.SEARCH, MenuTheme.SEARCH_HOVER, searchHover);
		Draw.roundedRect(graphics, searchFieldX, searchFieldY, searchFieldWidth, searchFieldHeight,
			MenuTheme.RADIUS_ROW, background);

		int centerY = searchFieldY + searchFieldHeight / 2;
		int iconX = searchFieldX + 8;
		boolean active = !searchQuery.isEmpty();
		int ink = active ? MenuTheme.TEXT : MenuTheme.PLACEHOLDER;

		Draw.ring(graphics, iconX, centerY - 1, 3, 1, ink);
		Draw.rotatedBar(graphics, iconX + 3.5F, centerY + 2.5F, 4.0F, 1.0F, 45.0F, ink);

		String shown = active ? searchQuery : searchPlaceholder;
		graphics.drawString(font, Draw.trim(font, shown, searchFieldWidth - 24),
			searchFieldX + 18, Draw.textY(font, searchFieldY, searchFieldHeight),
			active ? MenuTheme.TEXT : MenuTheme.PLACEHOLDER, false);
	}

	private void drawContentHeader(GuiGraphics graphics) {
		Font font = MenuFont.bold();
		Tab tab = activeView();
		String title = searching() ? text("menu.aurora.search") : tab.label;
		int textY = paneY + (headerHeight - font.lineHeight) / 2;
		graphics.drawString(font, Draw.trim(font, title, paneWidth - 140), paneX + CONTENT_INSET,
			textY, MenuTheme.TEXT, false);

		boolean results = searching();
		int count = results ? searchHits : featureCount(tab);

		// About is a metadata list, not a feature tab: a "0 features" badge
		// would be noise. Results always print, so an empty search is explicit.
		if (results || count > 0) {
			String countText = countLabel(results ? "menu.aurora.header.results" : "menu.aurora.header.features",
				count);
			Font small = MenuFont.regular();
			graphics.drawString(small, countText, paneX + paneWidth - CONTENT_INSET - small.width(countText),
				paneY + (headerHeight - small.lineHeight) / 2, MenuTheme.MUTED, false);
		}

		Draw.hairline(graphics, paneX + CONTENT_INSET, paneY + headerHeight - 1,
			paneWidth - CONTENT_INSET * 2, MenuTheme.DIVIDER);
	}

	private static int featureCount(Tab tab) {
		int count = 0;

		for (MenuWidget widget : tab.widgets) {
			if (widget instanceof FeatureCard) {
				count++;
			}
		}

		return count;
	}

	/**
	 * Count plus the right plural form. English only distinguishes one and
	 * many; Russian also needs the 2–4 form, which is why all three keys exist
	 * in both files instead of a single template.
	 */
	private static String countLabel(String key, int count) {
		int mod100 = count % 100;
		int mod10 = count % 10;
		String form = "many";

		if (mod10 == 1 && mod100 != 11) {
			form = "one";
		} else if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) {
			form = "few";
		}

		return count + " " + text(key + "." + form);
	}

	private void drawContent(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		Tab tab = activeView();
		int localMouseY = mouseX >= contentX && mouseX < contentX + contentWidth
			&& mouseY >= contentY && mouseY < contentY + contentHeight ? mouseY : -10_000;

		boolean clipped = Draw.pushScissor(graphics, contentX, contentY, contentX + contentWidth,
			contentY + contentHeight);

		try {
			drawRowGroups(graphics, tab);

			for (MenuWidget widget : tab.widgets) {
				if (widget.y + widget.height < contentY || widget.y > contentY + contentHeight) {
					continue;
				}

				widget.render(graphics, mouseX, localMouseY, delta);
			}

			drawContentFade(graphics, tab);
		} finally {
			if (clipped) {
				Draw.popScissor(graphics);
			}
		}

		drawScrollbar(graphics, tab);
	}

	/**
	 * Paints one surface behind each run of plain setting rows, so a section
	 * like "Vanilla crosshair" reads as a card instead of a row floating on the
	 * content well. Feature cards paint themselves and subheaders separate
	 * groups, so the scan only has to find the runs.
	 */
	private void drawRowGroups(GuiGraphics graphics, Tab tab) {
		int start = -1;

		for (int index = 0; index <= tab.widgets.size(); index++) {
			boolean grouped = index < tab.widgets.size() && isGroupRow(tab.widgets.get(index));

			if (grouped) {
				if (start < 0) {
					start = index;
				}
			} else if (start >= 0) {
				drawRowGroup(graphics, tab, start, index - 1);
				start = -1;
			}
		}
	}

	private void drawRowGroup(GuiGraphics graphics, Tab tab, int start, int end) {
		MenuWidget first = tab.widgets.get(start);
		MenuWidget last = tab.widgets.get(end);
		int top = first.y;
		int bottom = last.y + last.height;

		if (bottom < contentY || top > contentY + contentHeight || bottom - top < 1) {
			return;
		}

		Draw.roundedRect(graphics, contentX, top, contentWidth, bottom - top, MenuTheme.RADIUS_CARD,
			MenuTheme.CARD);

		for (int index = start + 1; index <= end; index++) {
			Draw.hairline(graphics, contentX + 10, tab.widgets.get(index).y,
				Math.max(0, contentWidth - 20), MenuTheme.DIVIDER);
		}
	}

	/**
	 * Softens the scissor edge.
	 *
	 * <p>A card cut in half by the viewport reads as a bug. A short gradient
	 * into the content colour hides the cut and doubles as the "there is more"
	 * hint, so it is only drawn on the side that still has content. The last
	 * few pixels are fully opaque: a gradient alone leaves the tops of sliced
	 * glyphs readable, which is what the half-visible title looked like.</p>
	 */
	private void drawContentFade(GuiGraphics graphics, Tab tab) {
		int height = Math.min(22, Math.max(12, contentHeight / 3));
		int solid = Math.max(4, height / 3);
		int bottom = contentY + contentHeight;

		if (tab.scroll > 0.5F) {
			graphics.fill(contentX, contentY, contentX + contentWidth, contentY + solid, MenuTheme.CONTENT);
			graphics.fillGradient(contentX, contentY + solid, contentX + contentWidth, contentY + height,
				MenuTheme.CONTENT, MenuTheme.WINDOW_FADE);
		}

		if (tab.scroll < tab.maxScroll - 0.5F) {
			graphics.fillGradient(contentX, bottom - height, contentX + contentWidth, bottom - solid,
				MenuTheme.WINDOW_FADE, MenuTheme.CONTENT);
			graphics.fill(contentX, bottom - solid, contentX + contentWidth, bottom, MenuTheme.CONTENT);
		}
	}

	private void drawScrollbar(GuiGraphics graphics, Tab tab) {
		if (tab.maxScroll <= 0.0F) {
			return;
		}

		int trackX = contentX + contentWidth + 3;
		int thumbHeight = Math.max(20, (int) (contentHeight * (float) contentHeight
			/ (contentHeight + tab.maxScroll)));
		int travel = Math.max(0, contentHeight - thumbHeight);
		int thumbY = contentY + (int) (travel * (tab.scroll / tab.maxScroll));

		Draw.roundedRect(graphics, trackX, contentY, 2, contentHeight, 1,
			Draw.fade(MenuTheme.SCROLL_TRACK, 0.45F + 0.55F * scrollWake));
		Draw.roundedRect(graphics, trackX, thumbY, 2, thumbHeight, 1,
			Draw.fade(MenuTheme.SCROLL_THUMB, 0.55F + 0.45F * scrollWake));
	}

	private void drawFooter(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		resetButton.render(graphics, mouseX, mouseY, delta);
		doneButton.render(graphics, mouseX, mouseY, delta);
	}

	// ---------------------------------------------------------------- input

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		layout();
		mouseX = menuX(mouseX);
		mouseY = menuY(mouseY);

		if (picker != null) {
			return picker.mouseClicked(mouseX, mouseY, button);
		}

		if (button == 0 && mouseX >= hamburgerX - 4 && mouseX < hamburgerX + HAMBURGER + 4
			&& mouseY >= hamburgerY - 4 && mouseY < hamburgerY + HAMBURGER + 4) {
			togglePopover();
			UiSound.click();
			return true;
		}

		if (popover != null && popover.mouseClicked(mouseX, mouseY, button)) {
			return true;
		}

		if (button == 0) {
			if (searchFieldVisible && mouseX >= searchFieldX && mouseX < searchFieldX + searchFieldWidth
				&& mouseY >= searchFieldY && mouseY < searchFieldY + searchFieldHeight) {
				if (!searchQuery.isEmpty()) {
					clearSearch();
					UiSound.click();
				}

				return true;
			}

			for (int index = 0; index < tabs.size(); index++) {
				Tab tab = tabs.get(index);

				if (mouseX >= tab.x && mouseX < tab.x + tab.width
					&& mouseY >= tab.y && mouseY < tab.y + tab.height) {
					// Picking a tab leaves the filter: the player asked for that
					// section, not for the results it happens to contain.
					clearSearch();

					if (index != activeTab) {
						contentDirection = index > activeTab ? 1 : -1;
						contentSettle = 0.0F;
						activeTab = index;
					}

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
				for (MenuWidget widget : activeView().widgets) {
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
		mouseX = menuX(mouseX);
		mouseY = menuY(mouseY);

		if (picker != null) {
			picker.mouseDragged(mouseX, mouseY);
			return true;
		}

		for (MenuWidget widget : activeView().widgets) {
			widget.mouseDragged(mouseX, mouseY);
		}

		return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		mouseX = menuX(mouseX);
		mouseY = menuY(mouseY);

		if (picker != null) {
			picker.mouseReleased(mouseX, mouseY);
		}

		for (MenuWidget widget : activeView().widgets) {
			widget.mouseReleased(mouseX, mouseY);
		}

		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		layout();
		mouseX = menuX(mouseX);
		mouseY = menuY(mouseY);

		if (picker != null) {
			return true;
		}

		if (popover != null && popover.isOver(mouseX, mouseY)) {
			return true;
		}

		Tab tab = activeView();

		if (tab.maxScroll > 0.0F && mouseX >= contentX && mouseX < contentX + contentWidth
			&& mouseY >= contentY && mouseY < contentY + contentHeight) {
			tab.scrollTarget = Math.max(0.0F, Math.min(tab.maxScroll,
				tab.scrollTarget - (float) scrollY * 34.0F));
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

			if (popover != null && popover.isOpen()) {
				popover.close();
				return true;
			}

			// The first Escape drops the filter, the second closes the menu:
			// closing on one key while a search is open would hide the reason
			// the list looks different.
			if (!searchQuery.isEmpty()) {
				clearSearch();
				return true;
			}

			onClose();
			return true;
		}

		if (picker == null && !searchQuery.isEmpty() && keyCode == GLFW.GLFW_KEY_BACKSPACE) {
			setSearchQuery(searchQuery.substring(0, searchQuery.length() - 1));
			return true;
		}

		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean charTyped(char codePoint, int modifiers) {
		// On a window too narrow for the field the search stays off, so a stray
		// keystroke cannot filter a list with no visible query.
		if (picker != null || !searchFieldVisible || codePoint < 32 || codePoint == 127) {
			return false;
		}

		// Control, alt and super combinations are shortcuts, not text.
		if ((modifiers & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT | GLFW.GLFW_MOD_SUPER)) != 0) {
			return false;
		}

		setSearchQuery(searchQuery + codePoint);
		return true;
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
		private final String labelKey;
		private final String label;
		private final List<MenuWidget> widgets = new ArrayList<>();
		private SubheaderRow searchHeader;
		private float contentHeight;
		private float scroll;
		private float scrollTarget;
		private float maxScroll;
		private float hover;
		private int x;
		private int y;
		private int width;
		private int height;

		private Tab(String labelKey) {
			this.labelKey = labelKey;
			this.label = Component.translatable(labelKey).getString();
		}

		/** Section header that groups this tab's hits in the search view. */
		private SubheaderRow searchHeader() {
			if (searchHeader == null) {
				searchHeader = new SubheaderRow(labelKey);
				searchHeader.setBaseHeight(SUBHEADER_HEIGHT);
			}

			return searchHeader;
		}
	}

	private final class TabBuilder {
		private final Tab tab;
		/** Card that following rows belong to; cleared by a subheader. */
		private FeatureCard currentCard;
		private String currentFeature;
		private MenuWidget lastAdded;

		private TabBuilder(String labelKey) {
			this.tab = new Tab(labelKey);
			tabs.add(this.tab);
		}

		private TabBuilder feature(String labelKey, String featureId) {
			FeatureCard card = new FeatureCard(labelKey, "feature.aurora." + featureId + ".desc", featureId,
				() -> aurora.features().isEnabled(featureId),
				value -> aurora.features().setEnabled(featureId, value));
			card.onOpen(() -> collapseSiblings(tab, card));
			tab.widgets.add(card);
			currentCard = card;
			currentFeature = featureId;
			lastAdded = card;
			return this;
		}

		private TabBuilder toggle(String labelKey, BooleanSupplier getter, Consumer<Boolean> setter) {
			return add(new ToggleRow(labelKey, getter, setter), ROW_HEIGHT);
		}

		private TabBuilder action(String labelKey, Runnable action) {
			return add(new ActionRow(labelKey, action), ROW_HEIGHT);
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
			// A section label closes the current card: what follows is a new
			// group, not another setting of the previous feature.
			currentCard = null;
			currentFeature = null;
			return add(new SubheaderRow(labelKey), SUBHEADER_HEIGHT);
		}

		private TabBuilder chipPair(ChipToggle left, ChipToggle right) {
			add(left, CHIP_HEIGHT);

			if (right != null) {
				add(right, CHIP_HEIGHT);
			}

			return this;
		}

		private TabBuilder add(MenuWidget widget, int height) {
			widget.setBaseHeight(height);
			widget.setParentFeature(currentFeature);

			if (currentCard != null) {
				currentCard.addChild(widget);
			} else {
				tab.widgets.add(widget);
			}

			lastAdded = widget;
			return this;
		}

		/** Applies a condition to the row just added, e.g. "only for Custom". */
		private TabBuilder enabledWhen(BooleanSupplier condition) {
			if (lastAdded != null) {
				lastAdded.setEnabledWhen(condition);
			}

			return this;
		}

		private void finish() {
			tab.contentHeight = 0.0F;
		}
	}
}
