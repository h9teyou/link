package dev.aurora.client.ui.menu;

import net.minecraft.client.gui.GuiGraphics;

import java.util.Locale;
import java.util.function.BooleanSupplier;

/**
 * Base class for a row in the menu content column.
 *
 * <p>Positions are assigned every frame by the screen from a stable
 * {@link #baseY()}, the current scroll offset and an optional fractional
 * {@link #setBaseBox(float, float) column box}, so a resized window or a sliding
 * panel never leaves a widget behind.</p>
 */
public abstract class MenuWidget {
	protected int x;
	protected int y;
	protected int width;
	protected int height;
	/** Eased 0..1 hover amount, so a row lights up instead of switching. */
	protected float hover;
	private float baseY;
	private float baseHeight;
	private float baseXFraction;
	private float baseWidthFraction = 1.0F;
	private boolean interactive = true;
	private String parentFeature;
	private BooleanSupplier enabledWhen;
	/** Lazily lower-cased {@link #searchText()}, so a keystroke does not allocate. */
	private String searchCache;

	public final float baseY() {
		return baseY;
	}

	public final void setBaseY(float value) {
		this.baseY = value;
	}

	public final float baseHeight() {
		return baseHeight;
	}

	public final void setBaseHeight(float value) {
		this.baseHeight = value;
	}

	/** Places the widget in a fraction of the row width, for two-column grids. */
	public final void setBaseBox(float xFraction, float widthFraction) {
		this.baseXFraction = xFraction;
		this.baseWidthFraction = widthFraction;
	}

	public final float baseXFraction() {
		return baseXFraction;
	}

	public final float baseWidthFraction() {
		return baseWidthFraction;
	}

	public final void place(int x, int y, int width, int height) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
	}

	public final void setInteractive(boolean value) {
		this.interactive = value;
	}

	public final boolean interactive() {
		return interactive;
	}

	/**
	 * Ties this row to a feature: the row is drawn dim and ignores clicks while
	 * the feature is off, so a sub-option never looks usable when its parent is
	 * disabled.
	 */
	public final void setParentFeature(String featureId) {
		this.parentFeature = featureId;
	}

	public final String parentFeature() {
		return parentFeature;
	}

	/**
	 * Extra condition on top of the parent feature, for options that only apply
	 * to one value of another row (the custom time slider, for instance).
	 */
	public final void setEnabledWhen(BooleanSupplier condition) {
		this.enabledWhen = condition;
	}

	public final boolean conditionHolds() {
		return enabledWhen == null || enabledWhen.getAsBoolean();
	}

	public final boolean isOver(double mouseX, double mouseY) {
		return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
	}

	/** Advances the eased hover amount and returns it. */
	protected final float hoverAmount(float deltaSeconds, boolean hovered) {
		hover = Draw.approach(hover, hovered ? 1.0F : 0.0F, 20.0F, deltaSeconds);
		return hover;
	}

	/** Hover tint for a flat row: the surface appears instead of popping. */
	protected final void rowSurface(GuiGraphics graphics, int baseColor, float deltaSeconds) {
		if (baseColor != 0) {
			Draw.roundedRect(graphics, x, y, width, height, MenuTheme.RADIUS_ROW, baseColor);
		}

		if (hover > 0.004F) {
			Draw.roundedRect(graphics, x, y, width, height, MenuTheme.RADIUS_ROW,
				Draw.fade(MenuTheme.ROW_HOVER, hover));
		}
	}

	public abstract void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds);

	/**
	 * Text this row is found by in the menu search, or {@code null} when the row
	 * is not a result (section headers, decorative rows). The default is "not a
	 * result", so only rows with a label opt in.
	 */
	public String searchText() {
		return null;
	}

	/** Case-insensitive substring match against {@link #searchText()}. */
	public final boolean matches(String lowerQuery) {
		String text = searchText();

		if (text == null) {
			return false;
		}

		if (searchCache == null) {
			searchCache = text.toLowerCase(Locale.ROOT);
		}

		return searchCache.contains(lowerQuery);
	}

	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		return false;
	}

	public void mouseDragged(double mouseX, double mouseY) {
	}

	public void mouseReleased(double mouseX, double mouseY) {
	}
}
