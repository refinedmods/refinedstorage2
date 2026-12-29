package com.refinedmods.refinedstorage.common.grid;

import com.refinedmods.refinedstorage.api.autocrafting.calculation.CancellationToken;
import com.refinedmods.refinedstorage.api.autocrafting.preview.Preview;
import com.refinedmods.refinedstorage.api.autocrafting.preview.TreePreview;
import com.refinedmods.refinedstorage.api.autocrafting.status.TaskStatus;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.autocrafting.AutocraftingNetworkComponent;
import com.refinedmods.refinedstorage.api.network.energy.EnergyNetworkComponent;
import com.refinedmods.refinedstorage.api.network.impl.node.grid.GridWatcherManager;
import com.refinedmods.refinedstorage.api.network.impl.node.grid.GridWatcherManagerImpl;
import com.refinedmods.refinedstorage.api.network.node.grid.EmptyGridOperations;
import com.refinedmods.refinedstorage.api.network.node.grid.GridOperations;
import com.refinedmods.refinedstorage.api.network.node.grid.GridWatcher;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.NoopStorage;
import com.refinedmods.refinedstorage.api.storage.Storage;
import com.refinedmods.refinedstorage.api.storage.TrackedResourceAmount;
import com.refinedmods.refinedstorage.api.storage.root.RootStorage;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.grid.Grid;
import com.refinedmods.refinedstorage.common.api.grid.GridStatus;
import com.refinedmods.refinedstorage.common.api.security.PlatformSecurityNetworkComponent;
import com.refinedmods.refinedstorage.common.api.storage.PlayerActor;
import com.refinedmods.refinedstorage.common.api.storage.root.FuzzyRootStorage;
import com.refinedmods.refinedstorage.common.api.support.network.item.NetworkItemContext;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceType;
import com.refinedmods.refinedstorage.common.api.support.slotreference.PlayerSlotReference;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

class WirelessGrid implements Grid {
    private final NetworkItemContext context;
    private final PlayerSlotReference playerSlotReference;
    private final GridWatcherManager watchers = new GridWatcherManagerImpl();

    WirelessGrid(final NetworkItemContext context, final PlayerSlotReference playerSlotReference) {
        this.context = context;
        this.playerSlotReference = playerSlotReference;
    }

    private Optional<StorageNetworkComponent> getStorage() {
        return context.resolveNetwork().map(network -> network.getComponent(StorageNetworkComponent.class));
    }

    private Optional<PlatformSecurityNetworkComponent> getSecurity() {
        return context.resolveNetwork().map(network -> network.getComponent(PlatformSecurityNetworkComponent.class));
    }

    private Optional<AutocraftingNetworkComponent> getAutocrafting() {
        return context.resolveNetwork().map(network -> network.getComponent(AutocraftingNetworkComponent.class));
    }

    @Override
    public void addWatcher(final GridWatcher watcher, final Class<? extends Actor> actorType) {
        context.drainEnergy(Platform.INSTANCE.getConfig().getWirelessGrid().getOpenEnergyUsage());
        final Optional<Network> optionalNetwork = context.resolveNetwork();
        final StorageNetworkComponent storage = optionalNetwork
            .map(network -> network.getComponent(StorageNetworkComponent.class))
            .orElse(null);
        final AutocraftingNetworkComponent autocrafting = optionalNetwork
            .map(network -> network.getComponent(AutocraftingNetworkComponent.class))
            .orElse(null);
        watchers.addWatcher(watcher, actorType, storage, autocrafting);
    }

    @Override
    public void removeWatcher(final GridWatcher watcher) {
        final Optional<Network> optionalNetwork = context.resolveNetwork(true);
        final StorageNetworkComponent storage = optionalNetwork
            .map(network -> network.getComponent(StorageNetworkComponent.class))
            .orElse(null);
        final AutocraftingNetworkComponent autocrafting = optionalNetwork
            .map(network -> network.getComponent(AutocraftingNetworkComponent.class))
            .orElse(null);
        watchers.removeWatcher(watcher, storage, autocrafting);
    }

    @Override
    public Storage getItemStorage() {
        return getStorage().map(Storage.class::cast).orElseGet(NoopStorage::new);
    }

    @Override
    public boolean isGridActive() {
        return getStatus() == GridStatus.ACTIVE;
    }

    @Override
    public GridStatus getStatus() {
        if (!context.isBound()) {
            return GridStatus.UNBOUND;
        }
        if (!context.isActive()) {
            return GridStatus.OUT_OF_ENERGY;
        }
        return context.resolveNetwork()
            .map(WirelessGrid::getNetworkStatus)
            .orElseGet(() -> context.isOutOfRange()
                ? GridStatus.NETWORK_OUT_OF_RANGE
                : GridStatus.NETWORK_UNREACHABLE);
    }

    private static GridStatus getNetworkStatus(final Network network) {
        if (!RefinedStorageApi.INSTANCE.isEnergyRequired()) {
            return GridStatus.ACTIVE;
        }
        final long stored = network.getComponent(EnergyNetworkComponent.class).getStored();
        return stored > 0 ? GridStatus.ACTIVE : GridStatus.NETWORK_OUT_OF_ENERGY;
    }

    @Override
    public List<TrackedResourceAmount> getResources(final Class<? extends Actor> actorType) {
        return getStorage().map(storage -> storage.getResources(actorType)).orElse(Collections.emptyList());
    }

    @Override
    public Set<PlatformResourceKey> getAutocraftableResources() {
        return getAutocrafting()
            .map(AutocraftingNetworkComponent::getOutputs)
            .map(outputs -> outputs.stream()
                .filter(PlatformResourceKey.class::isInstance)
                .map(PlatformResourceKey.class::cast)
                .collect(Collectors.toSet()))
            .orElse(Collections.emptySet());
    }

    @Override
    public Map<PlatformResourceKey, Set<TaskId>> getCurrentlyAutocrafting() {
        return getAutocrafting().map(autocrafting -> autocrafting.getStatuses()
            .stream()
            .filter(status -> status.info().resource() instanceof PlatformResourceKey)
            .collect(Collectors.groupingBy(
                status -> (PlatformResourceKey) status.info().resource(),
                Collectors.mapping(status -> status.info().id(), Collectors.toSet())
            ))).orElse(Collections.emptyMap());
    }

    @Override
    public List<TaskStatus> getAutocraftingTaskStatuses(final Set<TaskId> taskIds) {
        return getAutocrafting().map(autocrafting -> autocrafting
            .getStatuses()
            .stream()
            .filter(status -> taskIds.contains(status.info().id()))
            .toList()).orElse(Collections.emptyList());
    }

    @Override
    public GridOperations createOperations(final ResourceType resourceType, final ServerPlayer player) {
        return getStorage()
            .flatMap(rootStorage -> getSecurity()
                .map(security -> createGridOperations(resourceType, player, rootStorage, security)))
            .map(operations -> (GridOperations) new WirelessGridOperations(operations, context, watchers))
            .orElse(EmptyGridOperations.INSTANCE);
    }

    @Override
    public boolean canMenuStayOpen(final Player player) {
        return playerSlotReference.get(player).getItem() instanceof WirelessGridItem;
    }

    private GridOperations createGridOperations(final ResourceType resourceType,
                                                final ServerPlayer player,
                                                final RootStorage rootStorage,
                                                final PlatformSecurityNetworkComponent securityNetworkComponent) {
        final PlayerActor playerActor = new PlayerActor(player);
        final GridOperations operations = resourceType.createGridOperations(rootStorage, playerActor);
        final SecuredGridOperations secured = new SecuredGridOperations(player, securityNetworkComponent, operations);
        if (rootStorage instanceof FuzzyRootStorage fuzzyRootStorage) {
            return new FuzzyGridOperations(player, fuzzyRootStorage, secured);
        }
        return secured;
    }

    @Override
    public CompletableFuture<Optional<Preview>> getPreview(final ResourceKey resource, final long amount,
                                                           final CancellationToken cancellationToken) {
        return getAutocrafting()
            .map(autocrafting -> autocrafting.getPreview(resource, amount, cancellationToken))
            .orElseGet(() -> CompletableFuture.completedFuture(Optional.empty()));
    }

    @Override
    public CompletableFuture<Optional<TreePreview>> getTreePreview(final ResourceKey resource, final long amount,
                                                                   final CancellationToken cancellationToken) {
        return getAutocrafting()
            .map(autocrafting -> autocrafting.getTreePreview(resource, amount, cancellationToken))
            .orElseGet(() -> CompletableFuture.completedFuture(Optional.empty()));
    }

    @Override
    public CompletableFuture<Long> getMaxAmount(final ResourceKey resource, final CancellationToken cancellationToken) {
        return getAutocrafting()
            .map(autocrafting -> autocrafting.getMaxAmount(resource, cancellationToken))
            .orElseGet(() -> CompletableFuture.completedFuture(0L));
    }

    @Override
    public Optional<TaskId> startTask(final ResourceKey resource,
                                      final long amount,
                                      final Actor actor,
                                      final boolean notify,
                                      final CancellationToken cancellationToken) {
        return getAutocrafting().flatMap(
            autocrafting -> autocrafting.startTask(resource, amount, actor, notify, cancellationToken));
    }
}
