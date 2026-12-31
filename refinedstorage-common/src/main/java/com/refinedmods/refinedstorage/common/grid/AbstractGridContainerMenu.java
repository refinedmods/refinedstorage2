package com.refinedmods.refinedstorage.common.grid;

import com.refinedmods.refinedstorage.api.autocrafting.Pattern;
import com.refinedmods.refinedstorage.api.autocrafting.PatternRepository;
import com.refinedmods.refinedstorage.api.autocrafting.PatternRepositoryImpl;
import com.refinedmods.refinedstorage.api.autocrafting.calculation.CancellationToken;
import com.refinedmods.refinedstorage.api.autocrafting.preview.Preview;
import com.refinedmods.refinedstorage.api.autocrafting.preview.TreePreview;
import com.refinedmods.refinedstorage.api.autocrafting.status.TaskStatus;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.network.node.grid.GridExtractMode;
import com.refinedmods.refinedstorage.api.network.node.grid.GridInsertMode;
import com.refinedmods.refinedstorage.api.network.node.grid.GridWatcher;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.resource.repository.ResourceRepository;
import com.refinedmods.refinedstorage.api.resource.repository.ResourceRepositoryBuilder;
import com.refinedmods.refinedstorage.api.resource.repository.ResourceRepositoryBuilderImpl;
import com.refinedmods.refinedstorage.api.resource.repository.ResourceRepositoryFilter;
import com.refinedmods.refinedstorage.api.resource.repository.SortingDirection;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.tracked.TrackedResource;
import com.refinedmods.refinedstorage.common.Config;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.autocrafting.CancelablePreviewProvider;
import com.refinedmods.refinedstorage.common.api.grid.Grid;
import com.refinedmods.refinedstorage.common.api.grid.GridScrollMode;
import com.refinedmods.refinedstorage.common.api.grid.GridStatus;
import com.refinedmods.refinedstorage.common.api.grid.GridSynchronizer;
import com.refinedmods.refinedstorage.common.api.grid.strategy.GridExtractionStrategy;
import com.refinedmods.refinedstorage.common.api.grid.strategy.GridInsertionStrategy;
import com.refinedmods.refinedstorage.common.api.grid.strategy.GridScrollingStrategy;
import com.refinedmods.refinedstorage.common.api.grid.view.GridResource;
import com.refinedmods.refinedstorage.common.api.grid.view.GridResourceType;
import com.refinedmods.refinedstorage.common.api.storage.PlayerActor;
import com.refinedmods.refinedstorage.common.api.support.registry.PlatformRegistry;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;
import com.refinedmods.refinedstorage.common.autocrafting.PendingAutocraftingRequests;
import com.refinedmods.refinedstorage.common.grid.filter.FileGridFilterRepository;
import com.refinedmods.refinedstorage.common.grid.filter.GridFilter;
import com.refinedmods.refinedstorage.common.grid.filter.GridFilterManager;
import com.refinedmods.refinedstorage.common.grid.query.GridQueryParser;
import com.refinedmods.refinedstorage.common.grid.query.GridQueryParserException;
import com.refinedmods.refinedstorage.common.grid.strategy.ClientGridExtractionStrategy;
import com.refinedmods.refinedstorage.common.grid.strategy.ClientGridInsertionStrategy;
import com.refinedmods.refinedstorage.common.grid.strategy.ClientGridScrollingStrategy;
import com.refinedmods.refinedstorage.common.grid.view.pin.FilePinRepository;
import com.refinedmods.refinedstorage.common.grid.view.pin.Pin;
import com.refinedmods.refinedstorage.common.grid.view.pin.PinManager;
import com.refinedmods.refinedstorage.common.support.containermenu.AbstractResourceContainerMenu;
import com.refinedmods.refinedstorage.common.support.containermenu.HiddenSlot;
import com.refinedmods.refinedstorage.common.support.packet.c2s.C2SPackets;
import com.refinedmods.refinedstorage.common.support.packet.s2c.S2CPackets;
import com.refinedmods.refinedstorage.common.support.resource.ResourceContainerImpl;
import com.refinedmods.refinedstorage.common.support.stretching.ScreenSizeListener;
import com.refinedmods.refinedstorage.query.lexer.LexerTokenMappings;
import com.refinedmods.refinedstorage.query.parser.ParserOperatorMappings;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static java.util.Objects.requireNonNull;

public abstract class AbstractGridContainerMenu extends AbstractResourceContainerMenu
    implements GridWatcher, GridInsertionStrategy, GridExtractionStrategy, GridScrollingStrategy, ScreenSizeListener,
    CancelablePreviewProvider, GridSortingTypes.TrackedResourceProvider {
    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractGridContainerMenu.class);
    private static final GridQueryParser QUERY_PARSER = new GridQueryParser(
        LexerTokenMappings.DEFAULT_MAPPINGS,
        ParserOperatorMappings.DEFAULT_MAPPINGS
    );
    private static final PinManager PINS = new PinManager(
        FilePinRepository.create(),
        RefinedStorageApi.INSTANCE.getGridResourceRepositoryMapper(),
        () -> Platform.INSTANCE.getConfig().getGrid().isManualPinsEnabled(),
        () -> Platform.INSTANCE.getConfig().getGrid().isAutomaticAutocraftingPinsEnabled()
    );
    private static final GridFilterManager FILTERS = new GridFilterManager(
        FileGridFilterRepository.create()
    );

    private static final int GRID_FILTER_ICON_X = 152;
    private static final int GRID_FILTER_ICON_Y = 28;

    private static String lastSearchQuery = "";

    protected final Inventory playerInventory;

    private final ResourceRepository<GridResource> repository;
    private final PatternRepository playerInventoryPatterns = new PatternRepositoryImpl();
    private final Map<ResourceKey, TrackedResource> trackedResources = new HashMap<>();
    @Nullable
    private Grid grid;
    @Nullable
    private GridInsertionStrategy insertionStrategy;
    @Nullable
    private GridExtractionStrategy extractionStrategy;
    @Nullable
    private GridScrollingStrategy scrollingStrategy;
    private GridSynchronizer synchronizer;
    @Nullable
    private GridResourceType resourceTypeFilter;
    private GridStatus gridStatus;
    private final PendingAutocraftingRequests pendingAutocraftingRequests = new PendingAutocraftingRequests();
    private Set<TaskId> subscribedAutocraftingTaskIds = Set.of();
    private final AutocraftingTasks autocraftingTasks = new AutocraftingTasks();
    private boolean emptyResourceTypeWarningVisible;
    @Nullable
    private PendingGridUpdates pendingUpdates;
    private String searchText = "";
    private final GridFilterIconSlot filterIconSlot = new GridFilterIconSlot(
        ResourceContainerImpl.createForFilter(1),
        GRID_FILTER_ICON_X,
        GRID_FILTER_ICON_Y,
        () -> this.editingFilter
    );
    private boolean editingFilter;

    protected AbstractGridContainerMenu(
        final MenuType<? extends AbstractGridContainerMenu> menuType,
        final int syncId,
        final Inventory playerInventory,
        final GridData gridData
    ) {
        super(menuType, syncId);

        this.playerInventory = playerInventory;

        this.gridStatus = gridData.status();

        final ResourceRepositoryBuilder<GridResource> repositoryBuilder = createRepositoryBuilder(this);
        gridData.resources().forEach(gridResource -> {
            final ResourceAmount resourceAmount = gridResource.resourceAmount();
            final ResourceKey resource = resourceAmount.resource();
            repositoryBuilder.addResource(resource, resourceAmount.amount());
            gridResource.trackedResource()
                .ifPresent(trackedResource -> trackedResources.put(resource, trackedResource));
        });
        gridData.autocraftableResources().forEach(repositoryBuilder::addStickyResource);

        PINS.loadAutocrafting(gridData.currentlyAutocrafting());

        this.repository = repositoryBuilder.build();
        this.repository.setSort(
            Platform.INSTANCE.getConfig().getGrid().getSortingType().apply(this).apply(repository),
            Platform.INSTANCE.getConfig().getGrid().getSortingDirection()
        );
        this.repository.setFilterAndSort(andFilter(createBaseFilter(), createSavedFilter()));

        this.synchronizer = loadSynchronizer();
        this.resourceTypeFilter = loadResourceType();
        this.insertionStrategy = new ClientGridInsertionStrategy();
        this.extractionStrategy = new ClientGridExtractionStrategy();
        this.scrollingStrategy = new ClientGridScrollingStrategy();
        updateEmptyResourceTypeWarning();
    }

    protected AbstractGridContainerMenu(
        final MenuType<? extends AbstractGridContainerMenu> menuType,
        final int syncId,
        final Inventory playerInventory,
        final Grid grid
    ) {
        super(menuType, syncId, playerInventory.player);

        final ServerPlayer serverPlayer = (ServerPlayer) playerInventory.player;

        this.repository = createRepositoryBuilder(this).build();

        this.playerInventory = playerInventory;
        this.grid = grid;
        this.grid.addWatcher(this, PlayerActor.class);
        this.gridStatus = grid.getStatus();
        this.pendingUpdates = new PendingGridUpdates(serverPlayer);

        this.synchronizer = NoopGridSynchronizer.INSTANCE;
        initStrategies(serverPlayer);
    }

    private static ResourceRepositoryBuilder<GridResource> createRepositoryBuilder(
        final GridSortingTypes.TrackedResourceProvider sortingContext
    ) {
        return new ResourceRepositoryBuilderImpl<>(
            RefinedStorageApi.INSTANCE.getGridResourceRepositoryMapper(),
            GridSortingTypes.NAME.apply(sortingContext),
            GridSortingTypes.QUANTITY.apply(sortingContext)
        );
    }

    public void onResourceUpdate(final ResourceKey resource,
                                 final long amount,
                                 @Nullable final TrackedResource trackedResource) {
        LOGGER.debug("{} got updated with {}", resource, amount);
        repository.update(resource, amount);
        updateOrRemoveTrackedResource(resource, trackedResource);
        updateEmptyResourceTypeWarning();
    }

    @Override
    @Nullable
    public TrackedResource getTrackedResource(final GridResource resource) {
        return resource.getTrackedResource(this::getTrackedResource);
    }

    @Nullable
    public TrackedResource getTrackedResource(final ResourceKey resource) {
        return trackedResources.get(resource);
    }

    private void updateOrRemoveTrackedResource(final ResourceKey resource,
                                               @Nullable final TrackedResource trackedResource) {
        if (trackedResource == null) {
            trackedResources.remove(resource);
        } else {
            trackedResources.put(resource, trackedResource);
        }
    }

    public SortingDirection getSortingDirection() {
        return Platform.INSTANCE.getConfig().getGrid().getSortingDirection();
    }

    public void setSortingDirection(final SortingDirection sortingDirection) {
        Platform.INSTANCE.getConfig().getGrid().setSortingDirection(sortingDirection);
        repository.setSort(
            Platform.INSTANCE.getConfig().getGrid().getSortingType().apply(this).apply(repository),
            sortingDirection
        );
        repository.sort();
    }

    public GridSortingTypes getSortingType() {
        return Platform.INSTANCE.getConfig().getGrid().getSortingType();
    }

    public void setSortingType(final GridSortingTypes sortingType) {
        Platform.INSTANCE.getConfig().getGrid().setSortingType(sortingType);
        repository.setSort(
            sortingType.apply(this).apply(repository),
            Platform.INSTANCE.getConfig().getGrid().getSortingDirection()
        );
        repository.sort();
    }

    public GridViewType getViewType() {
        return Platform.INSTANCE.getConfig().getGrid().getViewType();
    }

    public void setViewType(final GridViewType viewType) {
        Platform.INSTANCE.getConfig().getGrid().setViewType(viewType);
        repository.sort();
    }

    public void setSearchField(final GridSearchField searchField) {
        searchField.addListener(text -> {
            final boolean valid = onSearchTextChanged(text);
            searchField.setValid(valid);
        });
        if (Platform.INSTANCE.getConfig().getGrid().isRememberSearchQuery()) {
            searchField.setValue(lastSearchQuery);
            searchField.addListener(AbstractGridContainerMenu::updateLastSearchQuery);
        }
    }

    private boolean onSearchTextChanged(final String text) {
        searchText = text;
        return setFilterAndSort();
    }

    private boolean setFilterAndSort() {
        try {
            repository.setFilterAndSort(andFilter(
                QUERY_PARSER.parse(searchText),
                andFilter(createBaseFilter(), createSavedFilter())
            ));
            return true;
        } catch (GridQueryParserException e) {
            repository.setFilterAndSort((_, _) -> false);
            return false;
        }
    }

    private static ResourceRepositoryFilter<GridResource> createSavedFilter() {
        final GridFilter active = FILTERS.getActive();
        if (active == null) {
            return (_, _) -> true;
        }
        try {
            return QUERY_PARSER.parse(active.query());
        } catch (GridQueryParserException e) {
            return (_, _) -> false;
        }
    }

    public static boolean isValidQuery(final String query) {
        try {
            QUERY_PARSER.parse(query);
            return true;
        } catch (GridQueryParserException e) {
            return false;
        }
    }

    public List<GridFilter> getFilters() {
        return FILTERS.getAll();
    }

    public boolean hasActiveFilter() {
        return FILTERS.hasActive();
    }

    public boolean isFilterActive(final int index) {
        return FILTERS.isActive(index);
    }

    public void addFilter(final String name, final String query) {
        FILTERS.addAndActivate(name, query, filterIconSlot.getResource());
        setFilterAndSort();
    }

    public void editFilter(final int playerInventoryY) {
        editingFilter = true;
        resized(playerInventoryY, 0, 0);
        if (!filterIconSlot.isEmpty() && getCarried().isEmpty()) {
            sendResourceSlotChange(filterIconSlot.index, false);
        }
    }

    public void stopEditingFilter() {
        editingFilter = false;
    }

    @Override
    protected Slot addSlot(final Slot slot) {
        if (editingFilter && slot.container != playerInventory && slot != filterIconSlot) {
            return super.addSlot(new HiddenSlot(slot));
        }
        return super.addSlot(slot);
    }

    public void toggleFilter(final int index) {
        FILTERS.toggle(index);
        setFilterAndSort();
    }

    public boolean tryClearActiveFilter() {
        if (!FILTERS.hasActive()) {
            return false;
        }
        FILTERS.clearActive();
        setFilterAndSort();
        return true;
    }

    public void removeFilter(final int index) {
        FILTERS.remove(index);
        setFilterAndSort();
    }

    public void moveFilter(final int from, final int to) {
        FILTERS.move(from, to);
    }

    private static ResourceRepositoryFilter<GridResource> createBaseFilter() {
        return andFilter(createResourceTypeFilter(), createViewTypeFilter());
    }

    private static ResourceRepositoryFilter<GridResource> createResourceTypeFilter() {
        return (_, resource) -> Platform.INSTANCE.getConfig().getGrid().getResourceType().flatMap(resourceTypeId ->
            RefinedStorageApi.INSTANCE
                .getGridResourceTypeRegistry()
                .get(resourceTypeId)
                .map(resourceType -> resourceType == resource.getType())
        ).orElse(true);
    }

    private static ResourceRepositoryFilter<GridResource> createViewTypeFilter() {
        return (v, resource) -> Platform.INSTANCE.getConfig().getGrid().getViewType()
            .accepts(resource.isAutocraftable(v), resource.getAmount(v));
    }

    private static ResourceRepositoryFilter<GridResource> andFilter(final ResourceRepositoryFilter<GridResource> a,
                                                                    final ResourceRepositoryFilter<GridResource> b) {
        return (view, resource) -> a.test(view, resource) && b.test(view, resource);
    }

    private static void updateLastSearchQuery(final String text) {
        lastSearchQuery = text;
    }

    @Override
    public void removed(final Player playerEntity) {
        super.removed(playerEntity);
        if (grid != null) {
            grid.removeWatcher(this);
        }
    }

    @Override
    public void resized(final int playerInventoryY, final int topYStart, final int topYEnd) {
        resetSlots();
        addPlayerInventory(playerInventory, 8, playerInventoryY, (before, after) -> {
            final Pattern beforePattern = RefinedStorageApi.INSTANCE.getPattern(before, playerInventory.player.level())
                .orElse(null);
            final Pattern afterPattern = RefinedStorageApi.INSTANCE.getPattern(after, playerInventory.player.level())
                .orElse(null);
            if (beforePattern != null) {
                playerInventoryPatterns.remove(beforePattern);
            }
            if (afterPattern != null) {
                playerInventoryPatterns.add(afterPattern, 0);
            }
        });
        addSlot(filterIconSlot);
    }

    public ResourceRepository<GridResource> getRepository() {
        return repository;
    }

    public List<Pin> getPins() {
        return PINS.getAll();
    }

    public boolean isManualPinsEnabled() {
        return PINS.isManualPinsEnabled();
    }

    public boolean hasPins() {
        return !PINS.getAll().isEmpty();
    }

    public void addPin(final int index, final GridResource gridResource) {
        PINS.add(index, gridResource);
    }

    public boolean hasPin(final GridResource gridResource) {
        return PINS.contains(gridResource);
    }

    public Pin removePin(final int index) {
        return PINS.remove(index);
    }

    @Override
    public void onActiveChanged(final boolean newActive) {
        updateStatus();
    }

    private void updateStatus() {
        if (grid == null || !(playerInventory.player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        final GridStatus newStatus = grid.getStatus();
        if (newStatus != gridStatus) {
            this.gridStatus = newStatus;
            S2CPackets.sendGridStatus(serverPlayer, newStatus);
        }
    }

    public void onStatusChanged(final GridStatus newStatus) {
        this.gridStatus = newStatus;
    }

    @Override
    public void onChanged(
        final ResourceKey resource,
        final long change,
        @Nullable final TrackedResource trackedResource
    ) {
        if (pendingUpdates != null) {
            pendingUpdates.onChanged(resource, change, trackedResource);
        }
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        updateStatus();
        if (pendingUpdates != null) {
            pendingUpdates.tryFlush();
        }
    }

    @Override
    public void invalidate() {
        if (playerInventory.player instanceof ServerPlayer serverPlayer) {
            initStrategies(serverPlayer);
            S2CPackets.sendGridClear(serverPlayer);
        }
    }

    private void initStrategies(final ServerPlayer player) {
        this.insertionStrategy = RefinedStorageApi.INSTANCE.createGridInsertionStrategy(
            this,
            player,
            requireNonNull(grid)
        );
        this.extractionStrategy = RefinedStorageApi.INSTANCE.createGridExtractionStrategy(
            this,
            player,
            requireNonNull(grid)
        );
        this.scrollingStrategy = RefinedStorageApi.INSTANCE.createGridScrollingStrategy(
            this,
            player,
            requireNonNull(grid)
        );
    }

    public boolean isActive() {
        return gridStatus == GridStatus.ACTIVE;
    }

    public GridStatus getStatus() {
        return gridStatus;
    }

    private GridSynchronizer loadSynchronizer() {
        return Platform.INSTANCE
            .getConfig()
            .getGrid()
            .getSynchronizer()
            .flatMap(id -> RefinedStorageApi.INSTANCE.getGridSynchronizerRegistry().get(id))
            .orElse(NoopGridSynchronizer.INSTANCE);
    }

    @Nullable
    private GridResourceType loadResourceType() {
        return Platform.INSTANCE
            .getConfig()
            .getGrid()
            .getResourceType()
            .flatMap(id -> RefinedStorageApi.INSTANCE.getGridResourceTypeRegistry().get(id))
            .orElse(null);
    }

    public GridSynchronizer getSynchronizer() {
        return synchronizer;
    }

    @Nullable
    public GridResourceType getResourceType() {
        return resourceTypeFilter;
    }

    public void toggleSynchronizer() {
        final PlatformRegistry<GridSynchronizer> registry = RefinedStorageApi.INSTANCE.getGridSynchronizerRegistry();
        final Config.GridEntry config = Platform.INSTANCE.getConfig().getGrid();
        final GridSynchronizer newSynchronizer = registry.nextOrNullIfLast(getSynchronizer());
        if (newSynchronizer == null) {
            config.clearSynchronizer();
        } else {
            registry.getId(newSynchronizer).ifPresent(config::setSynchronizer);
        }
        this.synchronizer = newSynchronizer == null ? NoopGridSynchronizer.INSTANCE : newSynchronizer;
    }

    public void toggleResourceType() {
        final PlatformRegistry<GridResourceType> registry = RefinedStorageApi.INSTANCE.getGridResourceTypeRegistry();
        final Config.GridEntry config = Platform.INSTANCE.getConfig().getGrid();
        final GridResourceType newResourceType = resourceTypeFilter == null
            ? Platform.INSTANCE.getItemGridResourceType()
            : registry.nextOrNullIfLast(resourceTypeFilter);
        if (newResourceType == null) {
            config.clearResourceType();
        } else {
            registry.getId(newResourceType).ifPresent(config::setResourceType);
        }
        this.resourceTypeFilter = newResourceType;
        this.repository.sort();
        updateEmptyResourceTypeWarning();
    }

    @Override
    public boolean onInsert(final GridInsertMode insertMode, final boolean tryAlternatives) {
        if (grid != null && !grid.isGridActive()) {
            return false;
        }
        if (insertionStrategy == null) {
            return false;
        }
        return insertionStrategy.onInsert(insertMode, tryAlternatives);
    }

    @Override
    public boolean onExtract(final PlatformResourceKey resource,
                             final GridExtractMode extractMode,
                             final boolean cursor) {
        if (grid != null && !grid.isGridActive()) {
            return false;
        }
        if (extractionStrategy == null) {
            return false;
        }
        return extractionStrategy.onExtract(resource, extractMode, cursor);
    }

    @Override
    public boolean onScroll(final PlatformResourceKey resource, final GridScrollMode scrollMode, final int slotIndex) {
        if (grid != null && !grid.isGridActive()) {
            return false;
        }
        if (scrollingStrategy == null) {
            return false;
        }
        return scrollingStrategy.onScroll(resource, scrollMode, slotIndex);
    }

    @Override
    public boolean onTransfer(final int slotIndex) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void taskStatusChanged(final TaskStatus status) {
        if (player instanceof ServerPlayer serverPlayer && subscribedAutocraftingTaskIds.contains(status.info().id())) {
            S2CPackets.sendGridAutocraftingTasksUpdate(serverPlayer, List.of(status));
        } else {
            autocraftingTasks.addOrUpdateStatus(status);
        }
    }

    @Override
    public void taskRemoved(final TaskId id) {
        if (player instanceof ServerPlayer serverPlayer) {
            S2CPackets.sendGridAutocraftingTaskRemoved(serverPlayer, id);
        } else {
            PINS.removeAutocraftingTask(id);
            autocraftingTasks.removeStatus(id);
        }
    }

    @Override
    public void taskAdded(final TaskStatus status) {
        if (player instanceof ServerPlayer serverPlayer
            && status.info().resource() instanceof PlatformResourceKey resource) {
            S2CPackets.sendGridAutocraftingTaskAdded(serverPlayer, resource, status.info().id());
        }
    }

    public void taskAdded(final PlatformResourceKey resource, final TaskId taskId) {
        PINS.addAutocraftingTask(resource, taskId);
    }

    public void setSubscribedAutocraftingTaskIds(final Set<TaskId> taskIds) {
        LOGGER.debug("Subscribed to autocrafting tasks: {}", taskIds);
        this.subscribedAutocraftingTaskIds = taskIds;
        if (grid != null && player instanceof ServerPlayer serverPlayer) {
            S2CPackets.sendGridAutocraftingTasksUpdate(serverPlayer, grid.getAutocraftingTaskStatuses(taskIds));
        }
    }

    public void trySubscribeToAutocraftingTasks(@Nullable final Pin pin) {
        final Set<TaskId> taskIds = getAutocraftingTaskIds(pin);
        if (!taskIds.equals(subscribedAutocraftingTaskIds)) {
            LOGGER.debug("Subscribing to autocrafting tasks: {}", taskIds);
            this.subscribedAutocraftingTaskIds = new HashSet<>(taskIds);
            C2SPackets.sendGridAutocraftingTasksSubscription(subscribedAutocraftingTaskIds);
        }
    }

    private static Set<TaskId> getAutocraftingTaskIds(@Nullable final Pin pin) {
        if (pin == null) {
            return Collections.emptySet();
        }
        final PlatformResourceKey resource = pin.getAutocraftingResource();
        if (resource == null) {
            return Collections.emptySet();
        }
        return PINS.getAutocraftingTasks(resource);
    }

    public boolean isAutocrafting(final ResourceKey resource) {
        return !PINS.getAutocraftingTasks(resource).isEmpty();
    }

    public Collection<TaskStatus> getAutocraftingTaskStatuses(final PlatformResourceKey resource) {
        return autocraftingTasks.getStatuses(resource);
    }

    public List<TaskStatus.Item> getAutocraftingTaskItems(final PlatformResourceKey resource) {
        return autocraftingTasks.getMergedItems(resource);
    }

    @SuppressWarnings("resource")
    @Override
    public ItemStack quickMoveStack(final Player playerEntity, final int slotIndex) {
        if (transferManager.transfer(slotIndex)) {
            return ItemStack.EMPTY;
        } else if (!playerEntity.level().isClientSide() && grid != null && grid.isGridActive()) {
            final Slot slot = getSlot(slotIndex);
            if (slot.hasItem() && insertionStrategy != null && canTransferSlot(slot)) {
                insertionStrategy.onTransfer(slot.index);
            }
        }
        return ItemStack.EMPTY;
    }

    protected boolean canTransferSlot(final Slot slot) {
        return true;
    }

    public void onClear() {
        repository.clear();
        trackedResources.clear();
    }

    @Nullable
    public final AutocraftableResourceHint getAutocraftableResourceHint(final Slot slot) {
        final ResourceKey resource = getResourceForAutocraftableHint(slot);
        if (resource == null) {
            return null;
        }
        return getAutocraftableResourceHint(resource);
    }

    @Nullable
    private AutocraftableResourceHint getAutocraftableResourceHint(final ResourceKey resource) {
        if (repository.isSticky(resource)) {
            return AutocraftableResourceHint.AUTOCRAFTABLE;
        }
        if (playerInventoryPatterns.getOutputs().contains(resource)) {
            return AutocraftableResourceHint.PATTERN_IN_INVENTORY;
        }
        return null;
    }

    @Nullable
    protected ResourceKey getResourceForAutocraftableHint(final Slot slot) {
        return null;
    }

    @Override
    public CompletableFuture<Optional<Preview>> getPreview(final ResourceKey resource, final long amount,
                                                           final CancellationToken cancellationToken) {
        final CompletableFuture<Optional<Preview>> previewRequest = requireNonNull(grid).getPreview(resource, amount,
            cancellationToken);
        pendingAutocraftingRequests.add(previewRequest, cancellationToken);
        return previewRequest;
    }

    @Override
    public CompletableFuture<Optional<TreePreview>> getTreePreview(final ResourceKey resource, final long amount,
                                                                   final CancellationToken cancellationToken) {
        final CompletableFuture<Optional<TreePreview>> treePreviewRequest = requireNonNull(grid)
            .getTreePreview(resource, amount, cancellationToken);
        pendingAutocraftingRequests.add(treePreviewRequest, cancellationToken);
        return treePreviewRequest;
    }

    @Override
    public CompletableFuture<Long> getMaxAmount(final ResourceKey resource, final CancellationToken cancellationToken) {
        final CompletableFuture<Long> maxAmountRequest = requireNonNull(grid).getMaxAmount(resource, cancellationToken);
        pendingAutocraftingRequests.add(maxAmountRequest, cancellationToken);
        return maxAmountRequest;
    }

    @Override
    public Optional<TaskId> startTask(final ResourceKey resource,
                                      final long amount,
                                      final Actor actor,
                                      final boolean notify,
                                      final CancellationToken cancellationToken) {
        return requireNonNull(grid).startTask(resource, amount, actor, notify, cancellationToken);
    }

    @Override
    public boolean stillValid(final Player player) {
        if (grid == null) {
            return false;
        }
        return grid.canMenuStayOpen(player);
    }

    @Override
    public void cancel() {
        pendingAutocraftingRequests.cancelAll();
    }

    public boolean isLargeSlot(final Slot slot) {
        return false;
    }

    public boolean isEmptyResourceTypeWarningVisible() {
        return emptyResourceTypeWarningVisible;
    }

    private void updateEmptyResourceTypeWarning() {
        final GridResourceType resourceType = getResourceType();
        if (resourceType == null) {
            emptyResourceTypeWarningVisible = false;
            return;
        }
        emptyResourceTypeWarningVisible = repository.copyBackingList()
            .getAll()
            .stream()
            .noneMatch(resource -> resourceType.getResourceType().equals(resource.getClass()));
    }
}
