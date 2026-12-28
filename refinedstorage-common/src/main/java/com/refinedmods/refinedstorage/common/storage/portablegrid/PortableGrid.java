package com.refinedmods.refinedstorage.common.storage.portablegrid;

import com.refinedmods.refinedstorage.api.autocrafting.calculation.CancellationToken;
import com.refinedmods.refinedstorage.api.autocrafting.preview.Preview;
import com.refinedmods.refinedstorage.api.autocrafting.preview.TreePreview;
import com.refinedmods.refinedstorage.api.autocrafting.status.TaskStatus;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.energy.EnergyStorage;
import com.refinedmods.refinedstorage.api.network.impl.node.grid.GridWatcherManager;
import com.refinedmods.refinedstorage.api.network.impl.node.grid.GridWatcherManagerImpl;
import com.refinedmods.refinedstorage.api.network.node.grid.EmptyGridOperations;
import com.refinedmods.refinedstorage.api.network.node.grid.GridOperations;
import com.refinedmods.refinedstorage.api.network.node.grid.GridWatcher;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.NoopStorage;
import com.refinedmods.refinedstorage.api.storage.StateTrackedStorage;
import com.refinedmods.refinedstorage.api.storage.Storage;
import com.refinedmods.refinedstorage.api.storage.StorageState;
import com.refinedmods.refinedstorage.api.storage.TrackedResourceAmount;
import com.refinedmods.refinedstorage.api.storage.root.RootStorage;
import com.refinedmods.refinedstorage.api.storage.tracked.TrackedResource;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.grid.Grid;
import com.refinedmods.refinedstorage.common.api.grid.GridStatus;
import com.refinedmods.refinedstorage.common.api.storage.PlayerActor;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceType;
import com.refinedmods.refinedstorage.common.storage.DiskInventory;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

class PortableGrid implements Grid {
    private final EnergyStorage energyStorage;
    private final DiskInventory diskInventory;
    private final GridWatcherManager watchers = new GridWatcherManagerImpl();
    private final StateTrackedStorage.@Nullable Listener diskListener;
    @Nullable
    private PortableGridStorage storage;

    PortableGrid(final EnergyStorage energyStorage, final DiskInventory diskInventory) {
        this(energyStorage, diskInventory, null);
    }

    PortableGrid(final EnergyStorage energyStorage,
                 final DiskInventory diskInventory,
                 final StateTrackedStorage.@Nullable Listener diskListener) {
        this.energyStorage = energyStorage;
        this.diskInventory = diskInventory;
        this.diskListener = diskListener;
    }

    void updateStorage() {
        if (storage != null) {
            watchers.detachAll(storage.getRootStorage(), null);
        }
        this.storage = diskInventory.resolve(0)
            .map(diskStorage -> new StateTrackedStorage(diskStorage, diskListener))
            .map(PortableGridStorage::new)
            .orElse(null);
        watchers.attachAll(getRootStorage(), null);
    }

    void activeChanged(final boolean active) {
        watchers.activeChanged(active);
    }

    StorageState getStorageState() {
        if (storage == null) {
            return StorageState.NONE;
        }
        if (!isGridActive()) {
            return StorageState.INACTIVE;
        }
        return storage.getState();
    }

    long getStored() {
        return storage != null ? storage.getStored() : 0;
    }

    long getCapacity() {
        return storage != null ? storage.getCapacity() : 0;
    }

    @Override
    public void addWatcher(final GridWatcher watcher, final Class<? extends Actor> actorType) {
        energyStorage.extract(Platform.INSTANCE.getConfig().getPortableGrid().getOpenEnergyUsage(), Action.EXECUTE);
        watchers.addWatcher(watcher, actorType, getRootStorage(), null);
    }

    @Override
    public void removeWatcher(final GridWatcher watcher) {
        watchers.removeWatcher(watcher, getRootStorage(), null);
    }

    @Nullable
    private RootStorage getRootStorage() {
        return storage != null ? storage.getRootStorage() : null;
    }

    @Override
    public Storage getItemStorage() {
        if (storage == null) {
            return new NoopStorage();
        }
        return storage.getRootStorage();
    }

    @Override
    public boolean isGridActive() {
        return getStatus() == GridStatus.ACTIVE;
    }

    @Override
    public GridStatus getStatus() {
        if (storage == null) {
            return GridStatus.DISK_MISSING;
        }
        if (RefinedStorageApi.INSTANCE.isEnergyRequired() && energyStorage.getStored() <= 0) {
            return GridStatus.OUT_OF_ENERGY;
        }
        return GridStatus.ACTIVE;
    }

    @Override
    public List<TrackedResourceAmount> getResources(final Class<? extends Actor> actorType) {
        if (storage == null) {
            return Collections.emptyList();
        }
        final RootStorage rootStorage = storage.getRootStorage();
        final Collection<ResourceAmount> all = rootStorage.getAll();
        final Map<ResourceKey, TrackedResource> trackedResources = rootStorage.getTrackedResourcesByActorType(
            actorType,
            all.stream().map(ResourceAmount::resource).collect(Collectors.toSet())
        );
        return all.stream().map(resource -> new TrackedResourceAmount(
            resource,
            trackedResources.get(resource.resource())
        )).toList();
    }

    @Override
    public Set<PlatformResourceKey> getAutocraftableResources() {
        return Collections.emptySet();
    }

    @Override
    public Map<PlatformResourceKey, Set<TaskId>> getCurrentlyAutocrafting() {
        return Collections.emptyMap();
    }

    @Override
    public List<TaskStatus> getAutocraftingTaskStatuses(final Set<TaskId> taskIds) {
        return Collections.emptyList();
    }

    @Override
    public GridOperations createOperations(final ResourceType resourceType, final ServerPlayer player) {
        if (storage == null) {
            return EmptyGridOperations.INSTANCE;
        }
        final RootStorage rootStorage = this.storage.getRootStorage();
        final GridOperations operations = resourceType.createGridOperations(rootStorage, new PlayerActor(player));
        return new PortableGridOperations(operations, energyStorage);
    }

    @Override
    public boolean canMenuStayOpen(final Player player) {
        return true;
    }

    @Override
    public CompletableFuture<Optional<Preview>> getPreview(final ResourceKey resource, final long amount,
                                                           final CancellationToken cancellationToken) {
        return CompletableFuture.completedFuture(Optional.empty());
    }

    @Override
    public CompletableFuture<Optional<TreePreview>> getTreePreview(final ResourceKey resource, final long amount,
                                                                   final CancellationToken cancellationToken) {
        return CompletableFuture.completedFuture(Optional.empty());
    }

    @Override
    public CompletableFuture<Long> getMaxAmount(final ResourceKey resource,
                                                final CancellationToken cancellationToken) {
        return CompletableFuture.completedFuture(0L);
    }

    @Override
    public Optional<TaskId> startTask(final ResourceKey resource,
                                      final long amount,
                                      final Actor actor,
                                      final boolean notify,
                                      final CancellationToken cancellationToken) {
        return Optional.empty();
    }
}
