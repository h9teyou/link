package dev.aurora.client.ui.menu;

import dev.aurora.Aurora;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.locale.Language;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * One expandable feature card in the Telegram-style content pane.
 *
 * <p>The card owns its header, its large switch, its child rows and the
 * animated body. Children are real {@link MenuWidget}s, so the search view can
 * reuse the same objects and a setting stays in sync with the config. The
 * header is one target (expand), the switch is another (toggle); a card with
 * no children toggles from the header instead.</p>
 *
 * <p>Height is a pure function of the wrapped description and the eased open
 * amount. The wrap is cached by content width and the search mask is
 * preallocated, so a frame allocates nothing.</p>
 */
public final class FeatureCard extends MenuWidget {
	private static final String[] NO_LINES = new String[0];
	private static final int CHILD_GAP = 2;
	private static final int BODY_PAD = 6;
	private static final int BODY_INSET = 8;
	private static final int CHILD_INSET = 8;
	private static final int CHEVRON_GAP = 18;

	private final String label;
	private final String description;
	private final String featureId;
	private final BooleanSupplier getter;
	private final Consumer<Boolean> setter;
	private final Runnable action;
	private final boolean actionCard;
	private final boolean alwaysOpen;
	private final String headerSearchText;
	private final List<MenuWidget> children = new ArrayList<>();
	private Runnable openListener;

	private String searchText;
	private boolean searchMode;
	private boolean searchHeaderMatch;
	private boolean expanded;
	private boolean toggleFailed;

	/** Eased 0..1 body amount; -1 means "not measured yet". */
	private float open = -1.0F;
	private float chevron;
	private float headerHover;
	private float knob = -1.0F;
	private int layoutWidth = -1;
	private int headerHeight;
	private int bodyHeight;
	private int textWidth;
	private String[] descLines = NO_LINES;

	public FeatureCard(String labelKey, String descriptionKey, String featureId, BooleanSupplier getter,
			Consumer<Boolean> setter) {
		this.label = Component.translatable(labelKey).getString();
		this.description = description(descriptionKey);
		this.featureId = featureId;
		this.getter = getter;
		this.setter = setter;
		this.action = null;
		this.actionCard = false;
		this.alwaysOpen = false;
		this.headerSearchText = (label + " " + description).toLowerCase(Locale.ROOT);
	}

	public FeatureCard(String labelKey, String descriptionKey, Runnable action) {
		this.label = Component.translatable(labelKey).getString();
		this.description = description(descriptionKey);
		this.featureId = null;
		this.getter = null;
		this.setter = null;
		this.action = action;
		this.actionCard = true;
		this.alwaysOpen = false;
		this.headerSearchText = (label + " " + description).toLowerCase(Locale.ROOT);
	}

	/** A card with no switch and no chevron: its children are always visible. */
	public FeatureCard(String labelKey, String descriptionKey) {
		this.label = Component.translatable(labelKey).getString();
		this.description = description(descriptionKey);
		this.featureId = null;
		this.getter = null;
		this.setter = null;
		this.action = null;
		this.actionCard = false;
		this.alwaysOpen = true;
		this.expanded = true;
		this.open = 1.0F;
		this.headerSearchText = (label + " " + description).toLowerCase(Locale.ROOT);
	}

	private static String description(String key) {
		// A missing key must not print "feature.aurora.x.desc" into the UI.
		return Language.getInstance().has(key) ? Component.translatable(key).getString() : "";
	}

	public FeatureCard addChild(MenuWidget child) {
		child.setParentFeature(featureId);
		children.add(child);
		layoutWidth = -1;
		searchText = null;
		return this;
	}

	/** Called after the user expands this card; the screen closes its siblings. */
	public FeatureCard onOpen(Runnable listener) {
		this.openListener = listener;
		return this;
	}

	public boolean hasChildren() {
		return !children.isEmpty();
	}

	public boolean hasSwitch() {
		return getter != null && setter != null;
	}

	public boolean hasChevron() {
		return hasChildren() && !alwaysOpen;
	}

	public boolean isOn() {
		return getter != null && getter.getAsBoolean();
	}

	public boolean isExpanded() {
		return effectiveOpenTarget();
	}

	public void setExpanded(boolean value) {
		if (alwaysOpen || searchMode) {
			return;
		}

		expanded = value;
	}

	/** The target of the current mode; the drawn height uses the eased value. */
	private boolean effectiveOpenTarget() {
		if (alwaysOpen) {
			return true;
		}

		if (searchMode) {
			return true;
		}

		return expanded;
	}

	public void setSearchFilter(String lowerQuery) {
		searchMode = true;
		searchHeaderMatch = headerSearchText.contains(lowerQuery);
		layoutWidth = -1;
	}

	public void clearSearchFilter() {
		searchMode = false;
		searchHeaderMatch = false;
		layoutWidth = -1;
	}

	private boolean isChildVisible(int index) {
		return true;
	}

	@Override
	public String searchText() {
		if (searchText == null) {
			StringBuilder builder = new StringBuilder(label).append(' ').append(description);

			for (MenuWidget child : children) {
				String text = child.searchText();

				if (text != null) {
					builder.append(' ').append(text);
				}
			}

			searchText = builder.toString();
		}

		return searchText;
	}

	/** The height this card wants at {@code width}, including its animated body. */
	public int heightFor(int width) {
		ensureLayout(width);
		float amount = open < 0.0F ? (effectiveOpenTarget() ? 1.0F : 0.0F) : open;
		return headerHeight + Math.round(Draw.smoothstep(amount) * bodyHeight);
	}

	private void ensureLayout(int width) {
		if (width == layoutWidth) {
			return;
		}

		layoutWidth = width;
		Font nameFont = MenuFont.bold();
		Font descFont = MenuFont.regular();
		int textX = MenuTheme.CARD_PAD_X + (hasChevron() ? CHEVRON_GAP : 0);
		int right = width - MenuTheme.CARD_PAD_X - textX;

		if (hasSwitch()) {
			right -= MenuTheme.SWITCH_WIDTH + 12;
		}

		if (actionCard) {
			right -= 16;
		}

		textWidth = Math.max(24, right);
		descLines = description.isEmpty() ? NO_LINES : Draw.wrap(descFont, description, textWidth);
		int descHeight = descLines.length == 0
			? 0
			: MenuTheme.DESCRIPTION_GAP + descLines.length * descFont.lineHeight;
		headerHeight = MenuTheme.CARD_PAD_Y * 2 + nameFont.lineHeight + descHeight;

		int body = 0;
		int visible = 0;

		for (int index = 0; index < children.size(); index++) {
			if (isChildVisible(index)) {
				body += Math.round(children.get(index).baseHeight());
				visible++;
			}
		}

		if (visible > 0) {
			body += BODY_INSET + BODY_PAD * 2 + (visible - 1) * CHILD_GAP;
		}

		bodyHeight = body;
	}

	/** Places the child rows inside the animated body; called after {@link #place}. */
	public void placeChildren() {
		if (children.isEmpty()) {
			return;
		}

		int childX = x + BODY_INSET + CHILD_INSET;
		int childWidth = Math.max(1, width - (BODY_INSET + CHILD_INSET) * 2);
		int cursor = y + headerHeight + BODY_INSET + BODY_PAD;
		boolean parentOn = getter == null || isOn();

		for (int index = 0; index < children.size(); index++) {
			MenuWidget child = children.get(index);

			if (!isChildVisible(index)) {
				child.place(childX, cursor, childWidth, 0);
				child.setInteractive(false);
				continue;
			}

			int childHeight = Math.round(child.baseHeight());
			child.place(childX, cursor, childWidth, childHeight);
			child.setInteractive(parentOn && child.conditionHolds());
			cursor += childHeight + CHILD_GAP;
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds) {
		Font nameFont = MenuFont.bold();
		Font descFont = MenuFont.regular();
		boolean on = isOn();
		boolean overHeader = interactive() && mouseX >= x && mouseX < x + width
			&& mouseY >= y && mouseY < y + headerHeight;
		headerHover = Draw.approach(headerHover, overHeader ? 1.0F : 0.0F, 20.0F, deltaSeconds);

		boolean target = effectiveOpenTarget();

		if (open < 0.0F) {
			open = target ? 1.0F : 0.0F;
		} else {
			open = Draw.approach(open, target ? 1.0F : 0.0F, 16.0F, deltaSeconds);

			if (Math.abs(open - (target ? 1.0F : 0.0F)) < 0.002F) {
				open = target ? 1.0F : 0.0F;
			}
		}

		chevron = Draw.approach(chevron, target ? 1.0F : 0.0F, 16.0F, deltaSeconds);

		int surface = Draw.mix(MenuTheme.CARD, MenuTheme.CARD_OPEN, open);
		Draw.roundedRect(graphics, x, y, width, height, MenuTheme.RADIUS_CARD, surface);

		if (headerHover > 0.004F) {
			Draw.roundedRect(graphics, x + 4, y + 4, width - 8, Math.max(8, headerHeight - 8),
				MenuTheme.RADIUS_CARD - 2, Draw.fade(MenuTheme.CARD_HOVER, headerHover));
		}

		int nameY = y + MenuTheme.CARD_PAD_Y;
		int textX = x + MenuTheme.CARD_PAD_X + (hasChevron() ? CHEVRON_GAP : 0);

		if (hasChevron()) {
			int chevronX = x + MenuTheme.CARD_PAD_X + 4;
			int chevronY = nameY + nameFont.lineHeight / 2;
			int chevronColor = Draw.mix(MenuTheme.MUTED, MenuTheme.TEXT_SOFT, headerHover);
			Draw.chevron(graphics, chevronX, chevronY, MenuTheme.CHEVRON_SIZE, 90.0F * chevron,
				chevronColor);
		}

		String shownName = Draw.trim(nameFont, label, textWidth);
		graphics.drawString(nameFont, shownName, textX, nameY, MenuTheme.TEXT, false);

		if (descLines.length > 0) {
			int descY = nameY + nameFont.lineHeight + MenuTheme.DESCRIPTION_GAP;

			for (int index = 0; index < descLines.length; index++) {
				graphics.drawString(descFont, descLines[index], textX,
					descY + index * descFont.lineHeight, MenuTheme.MUTED, false);
			}
		}

		if (hasSwitch()) {
			drawSwitch(graphics, mouseX, mouseY, on, deltaSeconds);
		} else if (actionCard) {
			int arrowX = x + width - MenuTheme.CARD_PAD_X - 2;
			int arrowY = y + headerHeight / 2;
			Draw.chevron(graphics, arrowX, arrowY, 4, 0.0F,
				Draw.mix(MenuTheme.MUTED, MenuTheme.TEXT_SOFT, headerHover));
		}

		if (open > 0.002F && bodyHeight > 0) {
			drawBody(graphics, mouseX, mouseY, deltaSeconds);
		}
	}

	private void drawSwitch(GuiGraphics graphics, int mouseX, int mouseY, boolean on, float deltaSeconds) {
		boolean hovered = interactive() && overSwitch(mouseX, mouseY);
		knob = knob < 0.0F
			? (on ? 1.0F : 0.0F)
			: Draw.approach(knob, on ? 1.0F : 0.0F, 26.0F, deltaSeconds);

		int trackX = x + width - MenuTheme.CARD_PAD_X - MenuTheme.SWITCH_WIDTH;
		int trackY = y + (headerHeight - MenuTheme.SWITCH_HEIGHT) / 2;
		int trackColor = on
			? MenuTheme.ACCENT
			: Draw.mix(MenuTheme.TRACK, MenuTheme.TRACK_HOVER, hovered ? 1.0F : 0.0F);

		if (!interactive()) {
			trackColor = Draw.alpha(trackColor, 110);
		}

		Draw.roundedRect(graphics, trackX, trackY, MenuTheme.SWITCH_WIDTH, MenuTheme.SWITCH_HEIGHT,
			MenuTheme.SWITCH_HEIGHT / 2, trackColor);

		int travel = MenuTheme.SWITCH_WIDTH - 6 - MenuTheme.SWITCH_KNOB * 2;
		int knobX = trackX + 3 + MenuTheme.SWITCH_KNOB + Math.round(travel * knob);
		int knobY = trackY + MenuTheme.SWITCH_HEIGHT / 2;
		Draw.circle(graphics, knobX, knobY + 1, MenuTheme.SWITCH_KNOB, 0x33000000);
		Draw.circle(graphics, knobX, knobY, MenuTheme.SWITCH_KNOB, MenuTheme.KNOB);
	}

	private void drawBody(GuiGraphics graphics, int mouseX, int mouseY, float deltaSeconds) {
		int bodyTop = y + headerHeight;
		int bodyBottom = y + height;

		if (bodyBottom <= bodyTop + 1) {
			return;
		}

		Draw.hairline(graphics, x + BODY_INSET + 4, bodyTop, width - (BODY_INSET + 4) * 2,
			MenuTheme.DIVIDER);
		boolean clipped = Draw.pushScissor(graphics, x + BODY_INSET - 2, bodyTop + 1,
			x + width - BODY_INSET + 2, bodyBottom);

		try {
			Draw.roundedRect(graphics, x + BODY_INSET, bodyTop + 2, width - BODY_INSET * 2,
				Math.max(0, bodyHeight - 4), 8, MenuTheme.BODY);

			for (int index = 0; index < children.size(); index++) {
				if (!isChildVisible(index)) {
					continue;
				}

				MenuWidget child = children.get(index);

				if (child.y + child.height < bodyTop || child.y > bodyBottom) {
					continue;
				}

				child.render(graphics, mouseX, mouseY, deltaSeconds);
			}
		} finally {
			if (clipped) {
				Draw.popScissor(graphics);
			}
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button != 0 || !isOver(mouseX, mouseY)) {
			return false;
		}

		if (hasSwitch() && overSwitch(mouseX, mouseY)) {
			toggle();
			return true;
		}

		if (mouseY < y + headerHeight) {
			if (actionCard && action != null) {
				action.run();
				UiSound.click();
				return true;
			}

			if (hasChevron()) {
				if (!searchMode) {
					expanded = !expanded;

					if (expanded && openListener != null) {
						openListener.run();
					}

					UiSound.click();
				}

				return true;
			}

			if (hasSwitch()) {
				toggle();
				return true;
			}

			return true;
		}

		if (open > 0.5F) {
			for (int index = 0; index < children.size(); index++) {
				if (!isChildVisible(index)) {
					continue;
				}

				if (children.get(index).mouseClicked(mouseX, mouseY, button)) {
					return true;
				}
			}
		}

		return false;
	}

	private boolean overSwitch(double mouseX, double mouseY) {
		int switchX = x + width - MenuTheme.CARD_PAD_X - MenuTheme.SWITCH_WIDTH;
		int switchY = y + (headerHeight - MenuTheme.SWITCH_HEIGHT) / 2;
		return mouseX >= switchX - 4 && mouseX < switchX + MenuTheme.SWITCH_WIDTH + 4
			&& mouseY >= switchY - 4 && mouseY < switchY + MenuTheme.SWITCH_HEIGHT + 4;
	}

	private void toggle() {
		if (getter == null || setter == null) {
			return;
		}

		try {
			setter.accept(!getter.getAsBoolean());
			UiSound.toggle();
		} catch (Throwable throwable) {
			if (!toggleFailed) {
				toggleFailed = true;
				Aurora.LOGGER.error("Feature {} could not be toggled from the menu", featureId, throwable);
			}
		}
	}

	@Override
	public void mouseDragged(double mouseX, double mouseY) {
		if (open <= 0.5F) {
			return;
		}

		for (int index = 0; index < children.size(); index++) {
			if (isChildVisible(index)) {
				children.get(index).mouseDragged(mouseX, mouseY);
			}
		}
	}

	@Override
	public void mouseReleased(double mouseX, double mouseY) {
		if (open <= 0.5F) {
			return;
		}

		for (int index = 0; index < children.size(); index++) {
			if (isChildVisible(index)) {
				children.get(index).mouseReleased(mouseX, mouseY);
			}
		}
	}
}
