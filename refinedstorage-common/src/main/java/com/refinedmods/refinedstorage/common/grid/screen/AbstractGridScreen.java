package com.refinedmods.refinedstorage.common.grid.screen;

import com.refinedmods.refinedstorage.api.autocrafting.status.TaskStatus;
import com.refinedmods.refinedstorage.api.network.node.grid.GridExtractMode;
import com.refinedmods.refinedstorage.api.network.node.grid.GridInsertMode;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.resource.repository.ResourceRepository;
import com.refinedmods.refinedstorage.api.storage.tracked.TrackedResource;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.RefinedStorageClientApi;
import com.refinedmods.refinedstorage.common.api.grid.GridScrollMode;
import com.refinedmods.refinedstorage.common.api.grid.GridStatus;
import com.refinedmods.refinedstorage.common.api.grid.view.GridResource;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;
import com.refinedmods.refinedstorage.common.grid.AbstractGridContainerMenu;
import com.refinedmods.refinedstorage.common.grid.AutocraftableResourceHint;
import com.refinedmods.refinedstorage.common.grid.NoopGridSynchronizer;
import com.refinedmods.refinedstorage.common.grid.screen.autocrafting.AutocraftableClientTooltipComponent;
import com.refinedmods.refinedstorage.common.grid.screen.autocrafting.AutocraftingTaskStatusClientTooltipComponent;
import com.refinedmods.refinedstorage.common.grid.screen.filter.GridFilterButton;
import com.refinedmods.refinedstorage.common.grid.screen.filter.GridFiltersPanel;
import com.refinedmods.refinedstorage.common.grid.screen.filter.SaveGridFilterScreen;
import com.refinedmods.refinedstorage.common.grid.view.ItemGridResource;
import com.refinedmods.refinedstorage.common.grid.view.pin.Pin;
import com.refinedmods.refinedstorage.common.support.ResourceSlotRendering;
import com.refinedmods.refinedstorage.common.support.StatusMessageRenderer;
import com.refinedmods.refinedstorage.common.support.containermenu.DisabledSlot;
import com.refinedmods.refinedstorage.common.support.containermenu.PropertyTypes;
import com.refinedmods.refinedstorage.common.support.containermenu.ResourceSlot;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
import com.refinedmods.refinedstorage.common.support.stretching.AbstractStretchingScreen;
import com.refinedmods.refinedstorage.common.support.tooltip.HelpClientTooltipComponent;
import com.refinedmods.refinedstorage.common.support.tooltip.SmallTextClientTooltipComponent;
import com.refinedmods.refinedstorage.common.support.widget.AutoSelectedSideButtonWidget;
import com.refinedmods.refinedstorage.common.support.widget.History;
import com.refinedmods.refinedstorage.common.support.widget.RedstoneModeSideButtonWidget;
import com.refinedmods.refinedstorage.common.support.widget.SearchIconWidget;
import com.refinedmods.refinedstorage.common.support.widget.TextMarquee;
import com.refinedmods.refinedstorage.common.util.ClientPlatformUtil;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import org.apiguardian.api.API;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.refinedmods.refinedstorage.common.support.Colors.gridInactiveBackground;
import static com.refinedmods.refinedstorage.common.support.Colors.gridSlotAutocraftable;
import static com.refinedmods.refinedstorage.common.support.Colors.gridSlotDraggedPinOverlay;
import static com.refinedmods.refinedstorage.common.support.Colors.gridSlotPatternInInventory;
import static com.refinedmods.refinedstorage.common.support.Colors.gridSlotPin;
import static com.refinedmods.refinedstorage.common.support.Colors.gridSlotUnavailable;
import static com.refinedmods.refinedstorage.common.support.Colors.textError;
import static com.refinedmods.refinedstorage.common.support.Colors.textLight;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;
import static net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED;

public abstract class AbstractGridScreen<T extends AbstractGridContainerMenu> extends AbstractStretchingScreen<T> {
    protected static final int CLEAR_BUTTON_SIZE = 7;

    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractGridScreen.class);

    private static final Identifier ROW_SPRITE = createIdentifier("grid/row");
    private static final Identifier PIN_SPRITE = createIdentifier("grid/pin");
    private static final int MODIFIED_JUST_NOW_MAX_SECONDS = 10;
    private static final int COLUMNS = 9;
    private static final List<String> SEARCH_FIELD_HISTORY = new ArrayList<>();
    private static final Component SEARCH_HELP = createTranslation("gui", "grid.search_help")
        .append("\n")
        .append(createTranslation("gui", "grid.search_help.mod_search").withStyle(ChatFormatting.GRAY))
        .append("\n")
        .append(createTranslation("gui", "grid.search_help.tag_search").withStyle(ChatFormatting.GRAY))
        .append("\n")
        .append(createTranslation("gui", "grid.search_help.tooltip_search").withStyle(ChatFormatting.GRAY));
    private static final Component PIN_HELP = createTranslation("gui", "grid.pin_help");
    private static final double DRAG_START_DISTANCE = 4;
    private static final int FILTER_BUTTON_X = 174;
    private static final int FILTER_BUTTON_Y = 5;

    protected final int bottomHeight;

    @Nullable
    GridSearchFieldWidget searchField;

    @Nullable
    private ResourceTypeSideButtonWidget resourceTypeSideButtonWidget;
    @Nullable
    private GridFilterButton filterButton;
    private final GridFiltersPanel filtersPanel;

    private int totalRows;
    private int currentGridSlotIndex;

    private int pinRows;
    private int currentPinSlotIndex;
    private int ticks;

    @Nullable
    private GridResource draggedPin;
    private int draggedPinInsertionIndex = -1;
    private boolean releaseOfOpeningClickPending = true;
    @Nullable
    private Vec2 pressedPosition;
    @Nullable
    private GridResource pressedGridResource;
    @Nullable
    private Pin pressedPin;

    private final TextMarquee scrollingCraftText = createCraftTextMarquee();
    private final TextMarquee craftText = createCraftTextMarquee();

    protected AbstractGridScreen(final T menu,
                                 final Inventory playerInventory,
                                 final Component title,
                                 final int bottomHeight,
                                 final int width,
                                 final int height) {
        super(menu, playerInventory, new TextMarquee(title, 70), width, height);
        this.bottomHeight = bottomHeight;
        this.filtersPanel = new GridFiltersPanel(menu, Minecraft.getInstance().font);
    }

    @Override
    protected void initStretching(final int rows, final int topHeight) {
        LOGGER.debug("Initializing grid screen - this shouldn't happen too much!");

        releaseOfOpeningClickPending = true;

        this.pinRows = calculatePinRows(rows);

        if (searchField == null) {
            searchField = new GridSearchFieldWidget(
                font,
                leftPos + 94 + 1,
                topPos + 6 + 1,
                73 - 6,
                new History(SEARCH_FIELD_HISTORY)
            );
        } else {
            searchField.setX(leftPos + 94 + 1);
            searchField.setY(topPos + 6 + 1);
        }
        getMenu().setSearchField(searchField);
        addWidget(searchField);

        getMenu().getRepository().setListener(this::updateScrollbar);
        updateScrollbar();

        if (getMenu().hasProperty(PropertyTypes.REDSTONE_MODE)) {
            addSideButton(new RedstoneModeSideButtonWidget(getMenu().getProperty(PropertyTypes.REDSTONE_MODE)));
        }
        addSideButton(new ViewTypeSideButtonWidget(getMenu()));
        resourceTypeSideButtonWidget = new ResourceTypeSideButtonWidget(getMenu());
        addSideButton(resourceTypeSideButtonWidget);
        addSideButton(new SortingDirectionSideButtonWidget(getMenu()));
        addSideButton(new SortingTypeSideButtonWidget(getMenu()));
        addSideButton(new AutoSelectedSideButtonWidget(searchField));

        addRenderableWidget(new SearchIconWidget(
            leftPos + 79,
            topPos + 5,
            () -> SEARCH_HELP,
            searchField
        ));

        filterButton = addRenderableWidget(new GridFilterButton(
            leftPos + FILTER_BUTTON_X,
            topPos + FILTER_BUTTON_Y,
            getMenu()::hasActiveFilter,
            this::filterButtonPressed
        ));

        final boolean onlyHasNoopSynchronizer = RefinedStorageApi.INSTANCE.getGridSynchronizerRegistry()
            .getAll()
            .stream()
            .allMatch(synchronizer -> synchronizer == NoopGridSynchronizer.INSTANCE);
        if (!onlyHasNoopSynchronizer) {
            addSideButton(new SynchronizationModeSideButtonWidget(getMenu()));
            searchField.addListener(this::trySynchronizeFromGrid);
        }
    }

    private void filterButtonPressed() {
        if (getMenu().tryClearActiveFilter()) {
            return;
        }
        final LocalPlayer player = minecraft.player;
        if (player == null) {
            return;
        }
        final String query = searchField != null ? searchField.getValue() : "";
        minecraft.setScreen(new SaveGridFilterScreen(this, getMenu(), player.getInventory(), query, () -> {
            if (searchField != null) {
                searchField.setValue("");
            }
        }));
    }

    @Override
    public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY,
                                   final float partialTicks) {
        if (filterButton == null) {
            super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
            return;
        }
        filtersPanel.update(
            mouseX,
            mouseY,
            filterButton.isMouseOver(mouseX, mouseY),
            filterButton.getX(),
            filterButton.getY() + filterButton.getHeight(),
            width
        );
        super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
        if (isHoveringResourceWithTooltip()) {
            filtersPanel.tryClose();
        }
        filtersPanel.render(graphics, mouseX, mouseY, partialTicks);
    }

    private boolean isHoveringResourceWithTooltip() {
        final boolean hoveringInventoryItem = hoveredSlot != null && hoveredSlot.hasItem();
        return hoveringInventoryItem || getCurrentGridResource() != null || getCurrentPinnedResource() != null;
    }

    @Override
    protected boolean isHovering(final int x, final int y, final int width, final int height, final double mouseX,
                                 final double mouseY) {
        return !filtersPanel.isMouseOver(mouseX, mouseY) && super.isHovering(x, y, width, height, mouseX, mouseY);
    }

    private boolean isHoveringGridSlot(final int slotX, final int slotY, final int mouseX, final int mouseY) {
        final boolean inX = mouseX >= slotX && mouseX <= slotX + 16;
        final boolean inY = mouseY >= slotY && mouseY <= slotY + 16;
        return inX && inY && !filtersPanel.isMouseOver(mouseX, mouseY);
    }

    private void trySynchronizeFromGrid(final String text) {
        getMenu().getSynchronizer().synchronizeFromGrid(text);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        trySynchronizeToGrid();
        trySubscribeToAutocraftingTasks();
        if (resourceTypeSideButtonWidget != null) {
            resourceTypeSideButtonWidget.setEmptyWarningVisible(getMenu().isEmptyResourceTypeWarningVisible());
        }
        ticks++;
    }

    private void trySynchronizeToGrid() {
        if (searchField == null) {
            return;
        }
        final String text = getMenu().getSynchronizer().getTextToSynchronizeToGrid();
        if (text == null || searchField.getValue().equals(text)) {
            return;
        }
        searchField.setValue(text);
    }

    private void trySubscribeToAutocraftingTasks() {
        menu.trySubscribeToAutocraftingTasks(getCurrentPinnedResource());
    }

    private void updateScrollbar() {
        this.totalRows = (int) Math.ceil((float) getMenu().getRepository().getViewList().size() / (float) COLUMNS);
        updateScrollbarRows(totalRows);
    }

    private boolean isOverPinArea(final int mouseX, final int mouseY) {
        final int relativeMouseX = mouseX - leftPos;
        final int relativeMouseY = mouseY - topPos;
        return relativeMouseX >= 7
            && relativeMouseX <= 168
            && relativeMouseY >= TOP_HEIGHT
            && relativeMouseY <= TOP_HEIGHT + (pinRows * ROW_SIZE);
    }

    private boolean isOverStorageArea(final int mouseX, final int mouseY) {
        final int relativeMouseX = mouseX - leftPos;
        final int relativeMouseY = mouseY - topPos;
        return relativeMouseX >= 7
            && relativeMouseX <= 168
            && isInStretchedArea(relativeMouseY);
    }

    @Override
    protected void renderStretchingBackground(final GuiGraphicsExtractor graphics, final int x, final int y,
                                              final int rows) {
        for (int row = 0; row < rows; ++row) {
            int textureY = 37;
            if (row == 0) {
                textureY = 19;
            } else if (row == rows - 1) {
                textureY = 55;
            }
            graphics.blit(GUI_TEXTURED, getTexture(), x, y + (ROW_SIZE * row), 0, textureY, imageWidth, ROW_SIZE,
                256, 256);
        }
    }

    @Override
    protected int getBottomHeight() {
        return bottomHeight;
    }

    @Override
    protected int getBottomV() {
        return 73;
    }

    private int calculatePinRows(final int visibleRows) {
        if (!getMenu().hasPins()) {
            return draggedPin != null ? 1 : 0;
        }
        final int wanted = calculateWantedPinRows();
        final int rowsAvailableForPins = visibleRows - 1;
        return Math.min(wanted, rowsAvailableForPins);
    }

    private int calculateWantedPinRows() {
        int pins = getMenu().getPins().size() + 1;
        if (draggedPinInsertionIndex >= 0) {
            pins++;
        }
        return (int) Math.ceil(pins / (float) COLUMNS);
    }

    @Override
    protected int getTopOffset() {
        return pinRows * ROW_SIZE;
    }

    @Override
    protected int modifyVisibleRows(final int rows) {
        return rows - pinRows;
    }

    @Override
    public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY,
                                  final float partialTicks) {
        super.extractBackground(graphics, mouseX, mouseY, partialTicks);
        renderPinRows(graphics, mouseX, mouseY, partialTicks);
        renderStatusMessage(graphics);
    }

    private void renderStatusMessage(final GuiGraphicsExtractor graphics) {
        final GridStatus status = getMenu().getStatus();
        if (status == GridStatus.ACTIVE) {
            return;
        }
        final Component message = createTranslation("gui", "grid.status." + status.name().toLowerCase(Locale.ROOT));
        StatusMessageRenderer.render(
            graphics,
            font,
            message,
            leftPos + 7 + 1,
            topPos + TOP_HEIGHT + 1,
            leftPos + 7 + (ROW_SIZE * COLUMNS) - 1,
            topPos + TOP_HEIGHT + 1 + (ROW_SIZE * getVisibleRows()) - 2,
            gridInactiveBackground
        );
    }

    private void renderPinRows(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY,
                               final float partialTicks) {
        final int x = (width - imageWidth) / 2;
        final int y = (height - imageHeight) / 2;
        currentPinSlotIndex = -1;
        for (int row = 0; row < pinRows; ++row) {
            renderPinRow(graphics, mouseX, mouseY, x, y, row, partialTicks);
        }
    }

    private void renderPinRow(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final int x,
                              final int y, final int row, final float partialTicks) {
        final int rowX = x + 7;
        final int rowY = y + TOP_HEIGHT + (row * ROW_SIZE);
        graphics.blitSprite(GUI_TEXTURED, ROW_SPRITE, rowX, rowY, 162, ROW_SIZE);
        if (!getMenu().isActive()) {
            return;
        }
        for (int column = 0; column < COLUMNS; ++column) {
            renderPinCell(graphics, mouseX, mouseY, row, rowX, column, rowY, partialTicks);
        }
    }

    private void renderPinCell(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final int row,
                               final int rowX, final int column, final int rowY, final float partialTicks) {
        final int slotX = rowX + 1 + (column * ROW_SIZE);
        final int slotY = rowY + 1;
        final int idx = (row * COLUMNS) + column;
        final boolean hovering = isHoveringGridSlot(slotX, slotY, mouseX, mouseY);
        if (hovering) {
            ClientPlatformUtil.renderSlotHighlightBack(graphics, slotX, slotY);
        }
        renderPinnedResource(graphics, idx, slotX, slotY, hovering, partialTicks);
        if (hovering) {
            ClientPlatformUtil.renderSlotHighlightFront(graphics, slotX, slotY);
        }
    }

    @Override
    protected void renderRows(final GuiGraphicsExtractor graphics,
                              final int x,
                              final int y,
                              final int topHeight,
                              final int rows,
                              final int mouseX,
                              final int mouseY,
                              final float partialTicks) {
        currentGridSlotIndex = -1;
        if (!getMenu().isActive()) {
            scrollingCraftText.resetState();
            return;
        }
        for (int row = 0; row < Math.max(totalRows, rows); ++row) {
            final int rowX = x + 7;
            final int rowY = y + topHeight + (row * ROW_SIZE) - getScrollbarOffset();
            final boolean isOutOfFrame = (rowY < y + topHeight - ROW_SIZE)
                || (rowY > y + topHeight + (ROW_SIZE * rows));
            if (isOutOfFrame) {
                continue;
            }
            renderRow(graphics, mouseX, mouseY, rowX, rowY, row, partialTicks);
        }
        if (currentGridSlotIndex == -1) {
            scrollingCraftText.resetState();
        }
    }

    private void renderRow(final GuiGraphicsExtractor graphics,
                           final int mouseX,
                           final int mouseY,
                           final int rowX,
                           final int rowY,
                           final int row,
                           final float partialTicks) {
        graphics.blitSprite(GUI_TEXTURED, ROW_SPRITE, rowX, rowY, 162, ROW_SIZE);
        for (int column = 0; column < COLUMNS; ++column) {
            renderCell(graphics, mouseX, mouseY, rowX, rowY, (row * COLUMNS) + column, column, partialTicks);
        }
    }

    private void renderCell(final GuiGraphicsExtractor graphics,
                            final int mouseX,
                            final int mouseY,
                            final int rowX,
                            final int rowY,
                            final int idx,
                            final int column,
                            final float partialTicks) {
        final ResourceRepository<GridResource> repository = getMenu().getRepository();
        final int slotX = rowX + 1 + (column * ROW_SIZE);
        final int slotY = rowY + 1;
        renderSlot(graphics, mouseX, mouseY, idx, repository, slotX, slotY, partialTicks);
    }

    @Override
    protected List<ClientTooltipComponent> getResourceSlotTooltip(final ResourceKey resource, final ResourceSlot slot) {
        final List<ClientTooltipComponent> tooltip = super.getResourceSlotTooltip(resource, slot);
        final AutocraftableResourceHint autocraftableHint = getMenu().getAutocraftableResourceHint(slot);
        if (autocraftableHint != null) {
            tooltip.add(AutocraftableClientTooltipComponent.autocraftable(autocraftableHint));
        }
        return tooltip;
    }

    @Override
    protected void extractSlot(final GuiGraphicsExtractor graphics, final Slot slot, final int mouseX,
                               final int mouseY) {
        tryRenderAutocraftableResourceHintBackground(graphics, slot);
        super.extractSlot(graphics, slot, mouseX, mouseY);
    }

    private void renderSlot(final GuiGraphicsExtractor graphics,
                            final int mouseX,
                            final int mouseY,
                            final int idx,
                            final ResourceRepository<GridResource> repository,
                            final int slotX,
                            final int slotY,
                            final float partialTicks) {
        final boolean hovering = isHoveringGridSlot(slotX, slotY, mouseX, mouseY);
        final boolean interact = hovering && isOverStorageArea(mouseX, mouseY);
        if (interact) {
            ClientPlatformUtil.renderSlotHighlightBack(graphics, slotX, slotY);
        }
        if (idx < repository.getViewList().size()) {
            renderGridResource(graphics, idx, repository, slotX, slotY, interact, partialTicks);
        }
        if (interact) {
            ClientPlatformUtil.renderSlotHighlightFront(graphics, slotX, slotY);
        }
    }

    private void renderGridResourceBackground(final GuiGraphicsExtractor graphics,
                                              final int slotX,
                                              final int slotY,
                                              final GridResource resource) {
        if (resource.isAutocraftable(getMenu().getRepository())) {
            renderSlotBackground(graphics, slotX, slotY, false, gridSlotAutocraftable);
        } else if (resource.getAmount(getMenu().getRepository()) == 0) {
            renderSlotBackground(graphics, slotX, slotY, false, gridSlotUnavailable);
        }
    }

    private void renderGridResource(final GuiGraphicsExtractor graphics, final int idx,
                                    final ResourceRepository<GridResource> repository,
                                    final int slotX, final int slotY, final boolean interact,
                                    final float partialTicks) {
        final GridResource resource = repository.getViewList().get(idx);
        renderGridResourceBackground(graphics, slotX, slotY, resource);
        renderResourceWithAmount(graphics, slotX, slotY, resource, partialTicks, interact);
        if (interact) {
            currentGridSlotIndex = idx;
        }
    }

    private void renderPinnedResource(final GuiGraphicsExtractor graphics, final int idx, final int slotX,
                                      final int slotY, final boolean hovering, final float partialTicks) {
        if (idx == draggedPinInsertionIndex && draggedPin != null) {
            renderSlotBackground(graphics, slotX, slotY, false, gridSlotPin);
            renderDraggedPinInsertHint(graphics, slotX, slotY);
            return;
        }
        final int normalizedIdx = draggedPinInsertionIndex >= 0 && idx > draggedPinInsertionIndex
            ? idx - 1
            : idx;
        final int totalPins = getMenu().getPins().size();
        if (normalizedIdx == totalPins) {
            renderSlotBackground(graphics, slotX, slotY, false, gridSlotPin);
            renderPinIcon(graphics, slotX, slotY, hovering, partialTicks);
            return;
        }
        if (normalizedIdx >= totalPins) {
            renderSlotBackground(graphics, slotX, slotY, false, gridSlotPin);
            return;
        }
        final Pin pin = getMenu().getPins().get(normalizedIdx);
        renderPinBackground(graphics, slotX, slotY, partialTicks, pin);
        renderResourceWithAmount(graphics, slotX, slotY, pin.gridResource(), partialTicks, hovering);
        if (hovering) {
            currentPinSlotIndex = normalizedIdx;
        }
    }

    private void renderPinBackground(final GuiGraphicsExtractor graphics, final int slotX, final int slotY,
                                     final float partialTicks, final Pin pin) {
        final ResourceKey autocraftingResource = pin.gridResource().getAutocraftingResource();
        final boolean autocraftingPin = !pin.manual();
        final boolean tasksRunning = autocraftingResource instanceof PlatformResourceKey resourceKey
            && getMenu().isAutocrafting(resourceKey);
        if (autocraftingPin || tasksRunning) {
            final int baseColorArgb = gridSlotAutocraftable;
            final int modifiedColorArgb = tasksRunning
                ? ((int) ((0.375F + 0.125F * (float) Math.sin((ticks + partialTicks) * 0.3F)) * 255F) << 24)
                  | (baseColorArgb & 0xFFFFFF)
                : baseColorArgb;
            renderSlotBackground(graphics, slotX, slotY, false, modifiedColorArgb);
        } else {
            renderSlotBackground(graphics, slotX, slotY, false, gridSlotPin);
        }
    }

    private void renderDraggedPinInsertHint(final GuiGraphicsExtractor graphics, final int slotX, final int slotY) {
        if (draggedPin == null) {
            return;
        }
        draggedPin.render(graphics, slotX, slotY);
        graphics.fill(slotX, slotY, slotX + 16, slotY + 16, gridSlotDraggedPinOverlay);
    }

    private void renderPinIcon(final GuiGraphicsExtractor graphics, final int slotX, final int slotY,
                               final boolean hovering, final float partialTicks) {
        final float time = ticks + partialTicks;
        final float alpha = 0.4F + 0.1F * (float) Math.sin(time * 0.2F);
        graphics.blitSprite(GUI_TEXTURED, PIN_SPRITE, slotX, slotY, 16, 16, alpha);
        if (hovering) {
            setDeferredTooltip(List.of(HelpClientTooltipComponent.createAlwaysDisplayed(PIN_HELP)));
        }
    }

    private void tryRenderAutocraftableResourceHintBackground(final GuiGraphicsExtractor graphics, final Slot slot) {
        if (!slot.isHighlightable() || !slot.isActive()) {
            return;
        }
        final AutocraftableResourceHint hint = getMenu().getAutocraftableResourceHint(slot);
        if (hint != null) {
            renderSlotBackground(graphics, slot.x, slot.y, getMenu().isLargeSlot(slot), getHintColor(hint));
        }
    }

    private static int getHintColor(final AutocraftableResourceHint hint) {
        return switch (hint) {
            case AUTOCRAFTABLE -> gridSlotAutocraftable;
            case PATTERN_IN_INVENTORY -> gridSlotPatternInInventory;
        };
    }

    private void renderResourceWithAmount(final GuiGraphicsExtractor graphics,
                                          final int slotX,
                                          final int slotY,
                                          final GridResource resource,
                                          final float partialTicks,
                                          final boolean hovering) {
        resource.render(graphics, slotX, slotY);
        renderAmount(graphics, slotX, slotY, resource, partialTicks, hovering);
    }

    public static void renderSlotBackground(final GuiGraphicsExtractor graphics,
                                            final int slotX,
                                            final int slotY,
                                            final boolean large,
                                            final int color) {
        final int offset = large ? 4 : 0;
        graphics.fill(
            slotX - offset,
            slotY - offset,
            slotX + 16 + offset,
            slotY + 16 + offset,
            color
        );
    }

    private void renderAmount(final GuiGraphicsExtractor graphics,
                              final int slotX,
                              final int slotY,
                              final GridResource resource,
                              final float partialTicks,
                              final boolean hovering) {
        final long amount = resource.getAmount(getMenu().getRepository());
        if (amount == 0 && resource.isAutocraftable(getMenu().getRepository())) {
            final TextMarquee text = hovering ? scrollingCraftText : craftText;
            text.updateStateAndRender(graphics, slotX, slotY, font, hovering, partialTicks);
            return;
        }
        final int color = getAmountColor(amount);
        final boolean large = minecraft.isEnforceUnicode() || Platform.INSTANCE.getConfig().getGrid().isLargeFont();
        final String text = resource.getDisplayedAmount(getMenu().getRepository());
        ResourceSlotRendering.renderAmount(graphics, slotX, slotY, text, color, large);
    }

    private static int getAmountColor(final long amount) {
        return amount == 0 ? textError : textLight;
    }

    @Override
    protected void extractTooltip(final GuiGraphicsExtractor graphics, final int x, final int y) {
        if (isOverStorageArea(x, y)) {
            renderOverStorageAreaTooltip(graphics, x, y);
            return;
        }
        if (isOverPinArea(x, y) && renderOverPinAreaTooltip(graphics, x, y)) {
            return;
        }
        if (getMenu().getCarried().isEmpty() && tryRenderAutocraftableResourceHintTooltip(graphics, x, y)) {
            return;
        }
        super.extractTooltip(graphics, x, y);
    }

    private boolean tryRenderAutocraftableResourceHintTooltip(final GuiGraphicsExtractor graphics, final int x,
                                                              final int y) {
        if (hoveredSlot == null || !hoveredSlot.hasItem()) {
            return false;
        }
        final AutocraftableResourceHint hint = getMenu().getAutocraftableResourceHint(hoveredSlot);
        if (hint == null) {
            return false;
        }
        final ItemStack stack = hoveredSlot.getItem();
        final List<Component> lines = getTooltipFromContainerItem(stack);
        final List<ClientTooltipComponent> processedLines = Platform.INSTANCE.processTooltipComponents(
            stack,
            graphics,
            x,
            stack.getTooltipImage(),
            lines
        );
        processedLines.add(AutocraftableClientTooltipComponent.autocraftable(hint));
        graphics.tooltip(font, processedLines, x, y, DefaultTooltipPositioner.INSTANCE, null);
        return true;
    }

    private void renderOverStorageAreaTooltip(final GuiGraphicsExtractor graphics, final int x, final int y) {
        final GridResource gridResource = getCurrentGridResource();
        if (gridResource != null) {
            renderGridResourceTooltip(graphics, x, y, gridResource);
            return;
        }
        final ItemStack carried = getMenu().getCarried();
        if (carried.isEmpty()) {
            return;
        }
        final List<ClientTooltipComponent> hints = RefinedStorageClientApi.INSTANCE.getGridInsertionHints()
            .getHints(carried);
        graphics.tooltip(font, hints, x, y, DefaultTooltipPositioner.INSTANCE, null);
    }

    private boolean renderOverPinAreaTooltip(final GuiGraphicsExtractor graphics, final int x, final int y) {
        final Pin pin = getCurrentPinnedResource();
        if (pin == null) {
            return false;
        }
        final PlatformResourceKey resource = pin.gridResource().getAutocraftingResource();
        if (resource == null) {
            return false;
        }
        final Collection<TaskStatus> statuses = getMenu().getAutocraftingTaskStatuses(resource);
        if (!statuses.isEmpty()) {
            graphics.tooltip(font, List.of(new AutocraftingTaskStatusClientTooltipComponent(statuses,
                getMenu().getAutocraftingTaskItems(resource))), x, y, DefaultTooltipPositioner.INSTANCE, null);
        } else {
            renderGridResourceTooltip(graphics, x, y, pin.gridResource());
        }
        return true;
    }

    private void renderGridResourceTooltip(final GuiGraphicsExtractor graphics,
                                           final int mouseX,
                                           final int mouseY,
                                           final GridResource resource) {
        final ItemStack stackContext = resource instanceof ItemGridResource itemResource
            ? itemResource.getItemStack()
            : ItemStack.EMPTY;
        final List<Component> lines = resource.getTooltip();
        final List<ClientTooltipComponent> processedLines = Platform.INSTANCE.processTooltipComponents(
            stackContext,
            graphics,
            mouseX,
            resource.getTooltipImage(),
            lines
        );
        final long amount = resource.getAmount(getMenu().getRepository());
        if (amount > 0 && Platform.INSTANCE.getConfig().getGrid().isDetailedTooltip()) {
            addDetailedTooltip(resource, processedLines);
        }
        if (resource.isAutocraftable(getMenu().getRepository())) {
            processedLines.add(amount == 0
                ? AutocraftableClientTooltipComponent.empty()
                : AutocraftableClientTooltipComponent.existing());
        }
        if (amount > 0) {
            processedLines.addAll(resource.getExtractionHints(getMenu().getCarried(), getMenu().getRepository()));
        }
        if (getMenu().isManualPinsEnabled() && !getMenu().hasPin(resource)) {
            processedLines.add(PinClientTooltipComponent.INSTANCE);
        }
        graphics.tooltip(font, processedLines, mouseX, mouseY, DefaultTooltipPositioner.INSTANCE, null);
    }

    private void addDetailedTooltip(final GridResource resource, final List<ClientTooltipComponent> lines) {
        final String amountInTooltip = resource.getAmountInTooltip(getMenu().getRepository());
        lines.add(new SmallTextClientTooltipComponent(
            createTranslation("misc", "total", amountInTooltip).withStyle(ChatFormatting.GRAY)
        ));
        final TrackedResource trackedResource = resource.getTrackedResource(getMenu()::getTrackedResource);
        if (trackedResource != null) {
            lines.add(new SmallTextClientTooltipComponent(
                getLastModifiedText(trackedResource).withStyle(ChatFormatting.GRAY)
            ));
        }
    }

    private MutableComponent getLastModifiedText(final TrackedResource trackedResource) {
        final LastModified lastModified = LastModified.calculate(trackedResource.getTime(), System.currentTimeMillis());
        if (isModifiedJustNow(lastModified)) {
            return createTranslation("misc", "last_modified.just_now", trackedResource.getSourceName());
        }

        String translationKey = lastModified.type().toString().toLowerCase();
        final boolean plural = lastModified.amount() != 1;
        if (plural) {
            translationKey += "s";
        }

        return createTranslation(
            "misc",
            "last_modified." + translationKey,
            lastModified.amount(),
            trackedResource.getSourceName()
        );
    }

    private boolean isModifiedJustNow(final LastModified lastModified) {
        return lastModified.type() == LastModified.Type.SECOND
            && lastModified.amount() <= MODIFIED_JUST_NOW_MAX_SECONDS;
    }

    @API(status = API.Status.INTERNAL)
    @Nullable
    public GridResource getCurrentGridResource() {
        if (currentGridSlotIndex < 0) {
            return null;
        }
        final List<GridResource> viewList = menu.getRepository().getViewList();
        if (currentGridSlotIndex >= viewList.size()) {
            return null;
        }
        return viewList.get(currentGridSlotIndex);
    }

    @Nullable
    public Pin getCurrentPinnedResource() {
        if (currentPinSlotIndex < 0) {
            return null;
        }
        final List<Pin> pins = menu.getPins();
        if (currentPinSlotIndex >= pins.size()) {
            return null;
        }
        return pins.get(currentPinSlotIndex);
    }

    @Override
    public void extractContents(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY,
                                final float partialTicks) {
        super.extractContents(graphics, mouseX, mouseY, partialTicks);
        if (searchField != null) {
            searchField.extractRenderState(graphics, 0, 0, 0);
        }
        renderDraggedPinnedResource(graphics, mouseX, mouseY);
    }

    private void renderDraggedPinnedResource(final GuiGraphicsExtractor graphics,
                                             final int mouseX,
                                             final int mouseY) {
        if (draggedPin == null) {
            return;
        }
        draggedPin.render(graphics, mouseX - 8, mouseY - 8);
    }

    @Override
    public void mouseMoved(final double mouseX, final double mouseY) {
        filtersPanel.mouseMoved(mouseX, mouseY);
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean mouseDragged(final MouseButtonEvent e, final double dx, final double dy) {
        if (filtersPanel.mouseDragged(e)) {
            return true;
        }
        final boolean canDrag = isFarEnoughFromPressedPosition(e.x(), e.y());
        final boolean nothingOnCursor = getMenu().getCarried().isEmpty() && draggedPin == null;
        if (e.button() == 0 && nothingOnCursor && canDrag && startDraggingPinnedResource()) {
            return true;
        } else if (draggedPin != null) {
            if (!canInsertDraggedPin(draggedPin, (int) e.x(), (int) e.y())) {
                draggedPinInsertionIndex = -1;
                return true;
            }
            final int relativeMouseX = (int) e.x() - leftPos - 7;
            final int relativeMouseY = (int) e.y() - topPos - 17;
            final int column = relativeMouseX / ROW_SIZE;
            final int row = relativeMouseY / ROW_SIZE;
            final int insertIndex = row * COLUMNS + column;
            draggedPinInsertionIndex = Math.clamp(insertIndex, 0, getMenu().getPins().size());
        }
        return super.mouseDragged(e, dx, dy);
    }

    private boolean isFarEnoughFromPressedPosition(final double mouseX, final double mouseY) {
        if (pressedPosition == null) {
            return false;
        }
        final double distanceX = mouseX - pressedPosition.x;
        final double distanceY = mouseY - pressedPosition.y;
        return distanceX * distanceX + distanceY * distanceY >= DRAG_START_DISTANCE * DRAG_START_DISTANCE;
    }

    private boolean canInsertDraggedPin(final GridResource pin, final int mouseX, final int mouseY) {
        return getMenu().isManualPinsEnabled() && isOverPinArea(mouseX, mouseY) && !getMenu().hasPin(pin);
    }

    private boolean startDraggingPinnedResource() {
        if (pressedGridResource != null && getMenu().isManualPinsEnabled()) {
            draggedPin = pressedGridResource;
            final boolean willPinRowAppear = !getMenu().hasPins();
            if (willPinRowAppear) {
                onPinsUpdated();
            }
            return true;
        }
        final int pressedPinIndex = pressedPin != null ? getMenu().getPins().indexOf(pressedPin) : -1;
        if (pressedPinIndex >= 0) {
            draggedPin = getMenu().removePin(pressedPinIndex).gridResource();
            onPinsUpdated();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(final MouseButtonEvent e) {
        clearPressed();
        if (filtersPanel.isOpen() && filtersPanel.mouseReleased(e)) {
            releaseOfOpeningClickPending = false;
            return true;
        }
        if (releaseOfOpeningClickPending) {
            releaseOfOpeningClickPending = false;
            return super.mouseReleased(e);
        }
        return mouseReleasedInGrid(e) || super.mouseReleased(e);
    }

    private boolean mouseReleasedInGrid(final MouseButtonEvent e) {
        if (draggedPin != null) {
            if (draggedPinInsertionIndex >= 0) {
                getMenu().addPin(draggedPinInsertionIndex, draggedPin);
            }
            clearDraggedPin();
            onPinsUpdated();
            return true;
        }
        final ItemStack carriedStack = getMenu().getCarried();
        final GridResource resource = getCurrentGridResource();
        if (mouseReleasedOnResource(e, resource, carriedStack)) {
            return true;
        }
        final Pin currentPin = getCurrentPinnedResource();
        final GridResource currentPinResource = currentPin != null ? currentPin.gridResource() : null;
        return mouseReleasedOnResource(e, currentPinResource, carriedStack);
    }

    private boolean mouseReleasedOnResource(final MouseButtonEvent e, @Nullable final GridResource resource,
                                            final ItemStack carriedStack) {
        if (canExtract(resource, carriedStack)) {
            mouseClickedInGrid(e.button(), resource);
            return true;
        }
        if (canInsert((int) e.x(), (int) e.y(), e.button(), carriedStack)) {
            mouseClickedInGrid(e.button());
            return true;
        }
        return resource != null
            && resource.isAutocraftable(getMenu().getRepository())
            && tryStartAutocrafting(resource);
    }

    private void clearDraggedPin() {
        draggedPin = null;
        draggedPinInsertionIndex = -1;
    }

    protected void onPinsUpdated() {
        this.pinRows = calculatePinRows(getVisibleRows());
        updateScrollbar();
    }

    @Override
    public boolean mouseClicked(final MouseButtonEvent e, final boolean doubleClick) {
        releaseOfOpeningClickPending = false;
        if (filtersPanel.isOpen() && filtersPanel.mouseClicked(e, doubleClick)) {
            return true;
        }
        if (searchField != null && searchField.mouseClicked(e, doubleClick)) {
            return true;
        }
        pressedPosition = new Vec2((float) e.x(), (float) e.y());
        pressedGridResource = getCurrentGridResource();
        pressedPin = getCurrentPinnedResource();
        return super.mouseClicked(e, doubleClick);
    }

    private void clearPressed() {
        pressedPosition = null;
        pressedGridResource = null;
        pressedPin = null;
    }

    private boolean canExtract(@Nullable final GridResource resource, final ItemStack carriedStack) {
        return resource != null
            && resource.canExtract(carriedStack, getMenu().getRepository())
            && !ClientPlatformUtil.isCommandOrControlDown();
    }

    private boolean canInsert(final int mouseX,
                              final int mouseY,
                              final int clickedButton,
                              final ItemStack carriedStack) {
        final boolean inBounds = isOverStorageArea(mouseX, mouseY) || isOverPinArea(mouseX, mouseY);
        return inBounds && !carriedStack.isEmpty() && (clickedButton == 0 || clickedButton == 1);
    }

    private boolean tryStartAutocrafting(final GridResource resource) {
        final ResourceAmount request = resource.createAutocraftingRequest();
        if (request == null) {
            return false;
        }
        RefinedStorageClientApi.INSTANCE.openAutocraftingPreview(List.of(request), this);
        return true;
    }

    private void mouseClickedInGrid(final int clickedButton) {
        final boolean rightClicked = clickedButton == 1;
        final GridInsertMode mode = rightClicked && !minecraft.hasShiftDown()
            ? GridInsertMode.SINGLE_RESOURCE
            : GridInsertMode.ENTIRE_RESOURCE;
        getMenu().onInsert(mode, rightClicked);
    }

    protected void mouseClickedInGrid(final int clickedButton, final GridResource resource) {
        resource.onExtract(
            getExtractMode(clickedButton),
            shouldExtractToCursor(),
            getMenu()
        );
    }

    private static GridExtractMode getExtractMode(final int clickedButton) {
        if (clickedButton == 1) {
            return GridExtractMode.HALF_RESOURCE;
        }
        return GridExtractMode.ENTIRE_RESOURCE;
    }

    private boolean shouldExtractToCursor() {
        return !minecraft.hasShiftDown();
    }

    @Override
    public boolean mouseScrolled(final double x, final double y, final double scrollX, final double scrollY) {
        // On Mac, when holding shift, the vertical scroll becomes a horizontal scroll.
        final double scroll = scrollX != 0 ? scrollX : scrollY;
        final boolean up = scroll < 0;
        if (filtersPanel.isOpen() && filtersPanel.mouseScrolled(x, y, scrollY)) {
            return true;
        }
        if (isOverStorageArea((int) x, (int) y)) {
            final GridResource resource = getCurrentGridResource();
            if (resource != null) {
                mouseScrolledInGrid(up, resource);
            }
        } else if (hoveredSlot != null && hoveredSlot.hasItem() && !(hoveredSlot instanceof DisabledSlot)) {
            mouseScrolledInInventory(up, hoveredSlot);
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    private void mouseScrolledInInventory(final boolean up, final Slot slot) {
        final int slotIndex = slot.getContainerSlot();
        mouseScrolledInInventory(up, slot.getItem(), slotIndex);
    }

    private void mouseScrolledInInventory(final boolean up, final ItemStack stack, final int slotIndex) {
        final GridScrollMode scrollMode = getScrollModeWhenScrollingOnInventoryArea(up);
        if (scrollMode == null) {
            return;
        }
        getMenu().getRepository().setPreventSorting(true);
        getMenu().onScroll(ItemResource.ofItemStack(stack), scrollMode, slotIndex);
    }

    private void mouseScrolledInGrid(final boolean up, final GridResource resource) {
        final GridScrollMode scrollMode = getScrollModeWhenScrollingOnGridArea(up);
        if (scrollMode == null) {
            return;
        }
        getMenu().getRepository().setPreventSorting(true);
        resource.onScroll(scrollMode, getMenu());
    }

    @Nullable
    private GridScrollMode getScrollModeWhenScrollingOnInventoryArea(final boolean up) {
        if (minecraft.hasShiftDown()) {
            return up ? GridScrollMode.INVENTORY_TO_GRID : GridScrollMode.GRID_TO_INVENTORY;
        }
        return null;
    }

    @Nullable
    private GridScrollMode getScrollModeWhenScrollingOnGridArea(final boolean up) {
        final boolean shift = minecraft.hasShiftDown();
        final boolean ctrlOrCmd = ClientPlatformUtil.isCommandOrControlDown();
        if (shift && ctrlOrCmd) {
            return null;
        }
        return getScrollModeWhenScrollingOnGridArea(up, shift, ctrlOrCmd);
    }

    @Nullable
    private static GridScrollMode getScrollModeWhenScrollingOnGridArea(final boolean up,
                                                                       final boolean shift,
                                                                       final boolean ctrl) {
        if (up) {
            if (shift) {
                return GridScrollMode.INVENTORY_TO_GRID;
            }
        } else {
            if (shift) {
                return GridScrollMode.GRID_TO_INVENTORY;
            } else if (ctrl) {
                return GridScrollMode.GRID_TO_CURSOR;
            }
        }
        return null;
    }

    @Override
    public boolean charTyped(final CharacterEvent event) {
        return (searchField != null && searchField.charTyped(event)) || super.charTyped(event);
    }

    @Override
    public boolean keyPressed(final KeyEvent event) {
        // First check if we have to prevent sorting.
        // Order matters. In auto-selected mode, the search field will swallow the SHIFT key.
        if (minecraft.hasShiftDown() && Platform.INSTANCE.getConfig().getGrid().isPreventSortingWhileShiftIsDown()) {
            getMenu().getRepository().setPreventSorting(true);
        }
        if (searchField != null && searchField.keyPressed(event)) {
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(final KeyEvent event) {
        if (getMenu().getRepository().setPreventSorting(false)) {
            getMenu().getRepository().sort();
        }
        return super.keyReleased(event);
    }

    private static TextMarquee createCraftTextMarquee() {
        return new TextMarquee(
            createTranslation("gui", "grid.craft"),
            16,
            textLight,
            true,
            (Minecraft.getInstance().isEnforceUnicode() || Platform.INSTANCE.getConfig().getGrid().isLargeFont())
                ? TextMarquee.Style.NORMAL_SLOT
                : TextMarquee.Style.SMALL_SLOT
        );
    }
}
