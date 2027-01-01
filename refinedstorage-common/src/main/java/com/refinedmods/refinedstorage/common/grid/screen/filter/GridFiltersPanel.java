package com.refinedmods.refinedstorage.common.grid.screen.filter;

import com.refinedmods.refinedstorage.common.api.RefinedStorageClientApi;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;
import com.refinedmods.refinedstorage.common.grid.AbstractGridContainerMenu;
import com.refinedmods.refinedstorage.common.grid.filter.GridFilter;
import com.refinedmods.refinedstorage.common.grid.screen.GridQuerySyntaxHighlighter;
import com.refinedmods.refinedstorage.common.support.tooltip.SmallText;
import com.refinedmods.refinedstorage.common.support.widget.ScrollbarWidget;

import java.util.List;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;

import static com.refinedmods.refinedstorage.common.support.Colors.autocraftingMonitorItem;
import static com.refinedmods.refinedstorage.common.support.Colors.autocraftingMonitorItemHover;
import static com.refinedmods.refinedstorage.common.support.Colors.gridFilterActive;
import static com.refinedmods.refinedstorage.common.support.Colors.gridFilterQuery;
import static com.refinedmods.refinedstorage.common.support.Colors.gridSlotDraggedPinOverlay;
import static com.refinedmods.refinedstorage.common.support.Colors.textDark;
import static com.refinedmods.refinedstorage.common.support.Colors.textLight;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;
import static net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED;

public class GridFiltersPanel {
    private static final Component TITLE = createTranslation("gui", "grid.saved_filters");
    private static final Component EMPTY = createTranslation("gui", "grid.saved_filters.empty");
    private static final Component REMOVE_FILTER = createTranslation("gui", "grid.saved_filters.remove");
    private static final Identifier ACTIVE = createIdentifier("grid/filter_active");
    private static final Identifier ROW = createIdentifier("grid/filter_row");
    private static final int ROW_SPRITE_WIDTH = 110;
    private static final int ROW_SPRITE_HEIGHT = 18;
    private static final Identifier CLEAR = createIdentifier("widget/clear");
    private static final Identifier CLEAR_FOCUSED = createIdentifier("widget/clear_focused");
    private static final int WIDTH = 120;
    private static final int HEADER_HEIGHT = 9;
    private static final int SCREEN_MARGIN = 4;
    private static final int VISIBLE_ROWS = 4;
    private static final int BUTTON_SIZE = 7;
    private static final int SCROLLBAR_TRACK_WIDTH = 9;
    private static final int SCROLLBAR_SPACING = 1;
    private static final Identifier SCROLLBAR_TRACK = createIdentifier("grid/filters_scrollbar");
    private static final int ICON_SIZE = 16;
    private static final int FILTER_SIZE = 12;
    private static final int TEXT_X = ICON_SIZE + 3;
    private static final long CLOSE_DELAY_MS = 250;
    private static final double DRAG_START_DISTANCE = 4;

    private final AbstractGridContainerMenu menu;
    private final Font font;
    private final ScrollbarWidget scrollbar;
    private final GridQuerySyntaxHighlighter syntaxHighlighter = GridQuerySyntaxHighlighter.forFilters();

    private boolean open;
    private long lastHoveredAt;
    private int x;
    private int y;

    private int pressedIndex = -1;
    private double pressedX;
    private double pressedY;
    private int draggedIndex = -1;
    private int insertionIndex = -1;

    public GridFiltersPanel(final AbstractGridContainerMenu menu, final Font font) {
        this.menu = menu;
        this.font = font;
        this.scrollbar = new ScrollbarWidget(0, 0, ScrollbarWidget.Type.SMALL, ICON_SIZE);
    }

    public void update(final int mouseX, final int mouseY, final boolean hoveringButton, final int buttonX,
                       final int buttonBottomY, final int screenWidth) {
        final long now = Util.getMillis();
        if (hoveringButton && !open) {
            open = true;
            x = Math.min(buttonX, screenWidth - WIDTH - SCREEN_MARGIN);
            y = buttonBottomY + SCREEN_MARGIN;
        }
        if (hoveringButton || (open && isMouseOver(mouseX, mouseY)) || isInteracting()) {
            lastHoveredAt = now;
        } else if (open && now - lastHoveredAt > CLOSE_DELAY_MS) {
            close();
        }
        if (open) {
            updateScrollbar();
        }
    }

    private boolean isInteracting() {
        return pressedIndex >= 0 || draggedIndex >= 0;
    }

    public void tryClose() {
        if (open && !isInteracting()) {
            close();
        }
    }

    private void close() {
        open = false;
        pressedIndex = -1;
        draggedIndex = -1;
        insertionIndex = -1;
    }

    public boolean isOpen() {
        return open;
    }

    private List<GridFilter> getFilters() {
        return menu.getFilters();
    }

    private boolean hasScrollbar() {
        return getFilters().size() > VISIBLE_ROWS;
    }

    private static int getRowHeight() {
        return SmallText.isSmall() ? 18 : 20;
    }

    private int getHeight() {
        return HEADER_HEIGHT + VISIBLE_ROWS * getRowHeight();
    }

    private int getListX() {
        return x;
    }

    private int getListY() {
        return y + HEADER_HEIGHT;
    }

    private int getListHeight() {
        return VISIBLE_ROWS * getRowHeight();
    }

    private int getScrollbarTrackX() {
        return x + WIDTH - SCROLLBAR_TRACK_WIDTH;
    }

    private int getRowWidth() {
        return WIDTH - SCROLLBAR_TRACK_WIDTH - SCROLLBAR_SPACING;
    }

    private int getScrollOffsetInPixels() {
        if (!hasScrollbar()) {
            return 0;
        }
        final int offset = (int) scrollbar.getOffset();
        return scrollbar.isSmoothScrolling() ? offset : offset * getRowHeight();
    }

    private void updateScrollbar() {
        scrollbar.setX(getScrollbarTrackX() + 1);
        scrollbar.setY(getListY() + 1);
        scrollbar.setHeight(getListHeight() - 2);
        final int hiddenRows = getFilters().size() - VISIBLE_ROWS;
        scrollbar.setMaxOffset(scrollbar.isSmoothScrolling() ? hiddenRows * getRowHeight() : hiddenRows);
        scrollbar.setEnabled(hasScrollbar());
    }

    public boolean isMouseOver(final double mouseX, final double mouseY) {
        if (!open) {
            return false;
        }
        final boolean inX = mouseX >= x && mouseX < x + WIDTH;
        return inX && mouseY >= y && mouseY < y + getHeight();
    }

    private static boolean isOverButton(final int buttonX, final int buttonY, final double mouseX,
                                        final double mouseY) {
        final boolean inX = mouseX >= buttonX && mouseX < buttonX + BUTTON_SIZE;
        return inX && mouseY >= buttonY && mouseY < buttonY + BUTTON_SIZE;
    }

    private int getRowAt(final double mouseX, final double mouseY) {
        if (mouseX < getListX() || mouseX >= getListX() + getRowWidth()) {
            return -1;
        }
        final double relativeY = mouseY - getListY();
        if (relativeY < 0 || relativeY >= VISIBLE_ROWS * getRowHeight()) {
            return -1;
        }
        final int index = (int) ((relativeY + getScrollOffsetInPixels()) / getRowHeight());
        return index < getFilters().size() ? index : -1;
    }

    private boolean isOverRemoveButton(final int rowIndex, final double mouseX, final double mouseY) {
        final int rowY = getRowY(rowIndex);
        final int buttonX = getListX() + getRowWidth() - BUTTON_SIZE - 1;
        final int buttonY = rowY + (getRowHeight() - BUTTON_SIZE) / 2;
        return isOverButton(buttonX, buttonY, mouseX, mouseY);
    }

    private int getRowY(final int index) {
        return getListY() + index * getRowHeight() - getScrollOffsetInPixels();
    }

    public void render(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY,
                       final float partialTicks) {
        if (!open) {
            return;
        }
        graphics.nextStratum();
        final int height = getHeight();
        TooltipRenderUtil.extractTooltipBackground(graphics, x, y, WIDTH, height, null);
        SmallText.render(graphics, font, TITLE.getVisualOrderText(), x, y + (SmallText.isSmall() ? 1 : -1),
            textLight, false, SmallText.DEFAULT_SCALE);
        final List<GridFilter> filters = getFilters();
        final int listBottom = getListY() + getListHeight();
        graphics.fill(getListX(), getListY(), x + WIDTH, listBottom, autocraftingMonitorItem);
        if (filters.isEmpty()) {
            renderEmpty(graphics);
        } else {
            renderRows(graphics, filters, listBottom, mouseX, mouseY);
        }
        graphics.blitSprite(GUI_TEXTURED, SCROLLBAR_TRACK, getScrollbarTrackX(), getListY(), SCROLLBAR_TRACK_WIDTH,
            getListHeight());
        scrollbar.extractRenderState(graphics, mouseX, mouseY, partialTicks);
        if (draggedIndex >= 0) {
            renderIcon(graphics, filters.get(draggedIndex), mouseX - 8, mouseY - 8);
        }
        renderButtonTooltip(graphics, mouseX, mouseY);
    }

    private void renderButtonTooltip(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
        final int row = draggedIndex < 0 ? getRowAt(mouseX, mouseY) : -1;
        if (row >= 0 && isOverRemoveButton(row, mouseX, mouseY)) {
            graphics.setTooltipForNextFrame(font, REMOVE_FILTER, mouseX, mouseY);
        }
    }

    private void renderEmpty(final GuiGraphicsExtractor graphics) {
        final float scale = SmallText.correctScale(SmallText.DEFAULT_SCALE);
        final int lineHeight = SmallText.isSmall() ? 7 : 9;
        final List<FormattedCharSequence> lines = font.split(EMPTY, (int) ((getRowWidth() - 8) / scale));
        int lineY = getListY() + (getListHeight() - lines.size() * lineHeight) / 2;
        for (final FormattedCharSequence line : lines) {
            final int lineX = getListX() + (getRowWidth() - (int) (font.width(line) * scale)) / 2;
            SmallText.render(graphics, font, line, lineX, lineY, textDark, false, SmallText.DEFAULT_SCALE);
            lineY += lineHeight;
        }
    }

    private void renderRows(final GuiGraphicsExtractor graphics, final List<GridFilter> filters,
                            final int listBottom, final int mouseX, final int mouseY) {
        graphics.enableScissor(getListX(), getListY(), getListX() + getRowWidth(), listBottom);
        final int firstIndex = getScrollOffsetInPixels() / getRowHeight();
        for (int index = firstIndex; index <= firstIndex + VISIBLE_ROWS; ++index) {
            final int rowY = getRowY(index);
            if (index >= filters.size()) {
                renderRowSeparator(graphics, rowY);
            } else {
                renderRow(graphics, index, rowY, mouseX, mouseY);
            }
        }
        graphics.disableScissor();
    }

    private void renderRow(final GuiGraphicsExtractor graphics, final int index, final int rowY,
                           final int mouseX, final int mouseY) {
        final int filterIndex = getFilterIndexAtDisplayPosition(index);
        final GridFilter filter = getFilters().get(filterIndex);
        final boolean ghost = draggedIndex >= 0 && index == insertionIndex;
        final int rowX = getListX();
        final int rowWidth = getRowWidth();
        final boolean hovered = draggedIndex < 0 && getRowAt(mouseX, mouseY) == index;
        if (hovered) {
            graphics.fill(rowX, rowY, rowX + rowWidth, rowY + getRowHeight() - 1, autocraftingMonitorItemHover);
        }
        renderRowSeparator(graphics, rowY);
        if (!ghost && menu.isFilterActive(filterIndex)) {
            graphics.fill(rowX, rowY, rowX + rowWidth, rowY + getRowHeight() - 1, gridFilterActive);
        }
        renderIcon(graphics, filter, rowX + 1, rowY + (getRowHeight() - ICON_SIZE) / 2);
        renderFilterText(graphics, filter, rowY, rowWidth - TEXT_X - (hovered ? BUTTON_SIZE + 3 : 1));
        if (ghost) {
            graphics.fill(rowX, rowY, rowX + rowWidth, rowY + getRowHeight() - 1, gridSlotDraggedPinOverlay);
        } else if (hovered) {
            final int buttonX = rowX + rowWidth - BUTTON_SIZE - 1;
            final int buttonY = rowY + (getRowHeight() - BUTTON_SIZE) / 2;
            final Identifier sprite = isOverRemoveButton(index, mouseX, mouseY) ? CLEAR_FOCUSED : CLEAR;
            graphics.blitSprite(GUI_TEXTURED, sprite, buttonX, buttonY, BUTTON_SIZE, BUTTON_SIZE);
        }
    }

    private void renderFilterText(final GuiGraphicsExtractor graphics, final GridFilter filter, final int rowY,
                                  final int textWidth) {
        final int textX = getListX() + TEXT_X;
        final int nameY = rowY + (SmallText.isSmall() ? 3 : 0);
        final int queryY = nameY + (SmallText.isSmall() ? 7 : 9);
        renderText(graphics, filter.name(), textX, nameY, textWidth, textDark);
        renderQuery(graphics, filter.query(), textX, queryY, textWidth);
    }

    private void renderQuery(final GuiGraphicsExtractor graphics, final String query, final int textX,
                             final int textY, final int maxWidth) {
        final float scale = SmallText.correctScale(SmallText.DEFAULT_SCALE);
        final FormattedText trimmed = font.substrByWidth(syntaxHighlighter.highlight(query), (int) (maxWidth / scale));
        SmallText.render(graphics, font, Language.getInstance().getVisualOrder(trimmed), textX, textY,
            gridFilterQuery, false, SmallText.DEFAULT_SCALE);
    }

    private void renderRowSeparator(final GuiGraphicsExtractor graphics, final int rowY) {
        final int spriteY = rowY + getRowHeight() - ROW_SPRITE_HEIGHT;
        graphics.blitSprite(GUI_TEXTURED, ROW, getListX(), spriteY, ROW_SPRITE_WIDTH, ROW_SPRITE_HEIGHT);
    }

    private void renderText(final GuiGraphicsExtractor graphics, final String text, final int textX,
                            final int textY, final int maxWidth, final int color) {
        final float scale = SmallText.correctScale(SmallText.DEFAULT_SCALE);
        final String trimmed = font.plainSubstrByWidth(text, (int) (maxWidth / scale));
        SmallText.render(graphics, font, trimmed, textX, textY, color, false, SmallText.DEFAULT_SCALE);
    }

    private int getFilterIndexAtDisplayPosition(final int position) {
        if (draggedIndex < 0 || insertionIndex < 0) {
            return position;
        }
        if (position == insertionIndex) {
            return draggedIndex;
        }
        int index = position;
        if (position > insertionIndex) {
            index--;
        }
        if (index >= draggedIndex) {
            index++;
        }
        return index;
    }

    private void renderIcon(final GuiGraphicsExtractor graphics, final GridFilter filter, final int iconX,
                            final int iconY) {
        final PlatformResourceKey icon = filter.icon();
        if (icon == null) {
            graphics.blitSprite(GUI_TEXTURED, ACTIVE, iconX + 2, iconY + 2, FILTER_SIZE, FILTER_SIZE);
            return;
        }
        RefinedStorageClientApi.INSTANCE.getResourceRendering(icon.getClass()).render(icon, graphics, iconX, iconY);
    }

    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        if (!isMouseOver(event.x(), event.y())) {
            return false;
        }
        final boolean clickedScrollbar = hasScrollbar() && scrollbar.mouseClicked(event, doubleClick);
        if (!clickedScrollbar && event.button() == 0) {
            leftClicked(event.x(), event.y());
        }
        return true;
    }

    private void leftClicked(final double mouseX, final double mouseY) {
        final int row = getRowAt(mouseX, mouseY);
        if (row >= 0 && isOverRemoveButton(row, mouseX, mouseY)) {
            menu.removeFilter(row);
            return;
        }
        pressedIndex = row;
        pressedX = mouseX;
        pressedY = mouseY;
    }

    public void mouseMoved(final double mouseX, final double mouseY) {
        if (open && hasScrollbar()) {
            scrollbar.mouseMoved(mouseX, mouseY);
        }
    }

    public boolean mouseDragged(final MouseButtonEvent event) {
        if (pressedIndex < 0 && draggedIndex < 0) {
            return false;
        }
        if (draggedIndex < 0 && isFarEnoughFromPressedPosition(event.x(), event.y())) {
            draggedIndex = pressedIndex;
            pressedIndex = -1;
        }
        if (draggedIndex >= 0) {
            insertionIndex = getInsertionIndex(event.x(), event.y());
        }
        return true;
    }

    private boolean isFarEnoughFromPressedPosition(final double mouseX, final double mouseY) {
        final double dx = mouseX - pressedX;
        final double dy = mouseY - pressedY;
        return dx * dx + dy * dy >= DRAG_START_DISTANCE * DRAG_START_DISTANCE;
    }

    private int getInsertionIndex(final double mouseX, final double mouseY) {
        if (!isMouseOver(mouseX, mouseY)) {
            return -1;
        }
        final int row = (int) Math.floor((mouseY - getListY() + getScrollOffsetInPixels()) / getRowHeight());
        return Math.clamp(row, 0, getFilters().size() - 1);
    }

    public boolean mouseReleased(final MouseButtonEvent event) {
        if (hasScrollbar() && scrollbar.mouseReleased(event)) {
            return true;
        }
        if (draggedIndex >= 0) {
            if (insertionIndex >= 0) {
                menu.moveFilter(draggedIndex, insertionIndex);
            }
            draggedIndex = -1;
            insertionIndex = -1;
            return true;
        }
        if (pressedIndex >= 0) {
            final int row = getRowAt(event.x(), event.y());
            if (row == pressedIndex) {
                menu.toggleFilter(row);
            }
            pressedIndex = -1;
            return true;
        }
        return isMouseOver(event.x(), event.y());
    }

    public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollY) {
        if (!isMouseOver(mouseX, mouseY)) {
            return false;
        }
        if (hasScrollbar()) {
            scrollbar.mouseScrolled(mouseX, mouseY, 0, scrollY);
        }
        return true;
    }
}
