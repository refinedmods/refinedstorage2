package com.refinedmods.refinedstorage.api.network.impl.node.iface;

import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.autocrafting.AutocraftingNetworkComponent;
import com.refinedmods.refinedstorage.api.network.impl.autocrafting.OwnedAutocraftingTasks;
import com.refinedmods.refinedstorage.api.network.impl.node.ConfigurableEnergyNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.externalstorage.ExposedExternalStorage;
import com.refinedmods.refinedstorage.api.network.impl.node.iface.externalstorage.InterfaceExternalStorageProvider;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeActor;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeType;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.Storage;
import com.refinedmods.refinedstorage.api.storage.root.RootStorage;

import java.util.Collection;
import java.util.Map;
import java.util.function.ToLongFunction;

import org.jspecify.annotations.Nullable;

public class InterfaceNetworkNode extends ConfigurableEnergyNetworkNode {
    private final Actor actor = new NetworkNodeActor(this);
    private final OwnedAutocraftingTasks<InterfaceAutocraftingTask> autocraftingTasks =
        new OwnedAutocraftingTasks<>(this::insertAutocraftingOutput);
    @Nullable
    private InterfaceExportState exportState;
    @Nullable
    private InterfaceTransferResult @Nullable [] lastResults;
    private ToLongFunction<ResourceKey> transferQuotaProvider = _ -> Long.MAX_VALUE;

    public InterfaceNetworkNode(final NetworkNodeType type, final long energyUsage) {
        super(type, energyUsage);
    }

    @Override
    public void setNetwork(@Nullable final Network network) {
        super.setNetwork(network);
        autocraftingTasks.setNetwork(network);
    }

    public void onFiltersChanged() {
        notifyListeners(new InterfaceFiltersChangedEvent());
    }

    public void onExportedResourcesChanged() {
        notifyListeners(new InterfaceExportedResourcesChangedEvent());
    }

    public void setTransferQuotaProvider(final ToLongFunction<ResourceKey> transferQuotaProvider) {
        this.transferQuotaProvider = transferQuotaProvider;
    }

    public void setAutocrafting(final boolean autocrafting) {
        autocraftingTasks.setEnabled(autocrafting);
    }

    public Map<TaskId, InterfaceAutocraftingTask> getAutocraftingTasks() {
        return autocraftingTasks.getAll();
    }

    public void setAutocraftingTasks(final Map<TaskId, InterfaceAutocraftingTask> autocraftingTasks) {
        this.autocraftingTasks.setAll(autocraftingTasks);
    }

    public void setAutocraftingTasksListener(final Runnable autocraftingTasksListener) {
        this.autocraftingTasks.setChangeListener(autocraftingTasksListener);
    }

    public boolean isActingAsExternalStorage() {
        if (network == null) {
            return false;
        }
        return network.getComponent(StorageNetworkComponent.class).hasSource(
            this::isStorageAnExternalStorageProviderThatReferencesMe
        );
    }

    private boolean isStorageAnExternalStorageProviderThatReferencesMe(final Storage storage) {
        return storage instanceof ExposedExternalStorage proxy
            && proxy.getExternalStorageProvider() instanceof InterfaceExternalStorageProvider interfaceProvider
            && interfaceProvider.getInterface() == this;
    }

    @Nullable
    public InterfaceExportState getExportState() {
        return exportState;
    }

    public void setExportState(@Nullable final InterfaceExportState exportState) {
        this.exportState = exportState;
        this.lastResults = exportState != null
            ? new InterfaceTransferResult[exportState.getSlots()]
            : null;
    }

    @Override
    public void doWork() {
        super.doWork();
        if (exportState == null || network == null || !isActive()) {
            return;
        }
        final RootStorage storage = network.getComponent(StorageNetworkComponent.class);
        for (int i = 0; i < exportState.getSlots(); ++i) {
            updateSlot(exportState, i, storage);
        }
    }

    private void updateSlot(final InterfaceExportState state, final int index, final RootStorage storage) {
        final ResourceKey want = state.getRequestedResource(index);
        final ResourceKey got = state.getExportedResource(index);
        if (want == null && got == null) {
            updateResult(index, null);
        } else if (want == null) {
            clearSlot(state, index, got, storage);
        } else if (got == null) {
            updateEmptySlot(state, index, want, storage);
        } else {
            final boolean valid = state.isExportedResourceValid(want, got);
            if (!valid) {
                clearSlot(state, index, got, storage);
            } else {
                updateSlot(state, index, got, storage);
            }
        }
    }

    private void updateSlot(final InterfaceExportState state,
                            final int slot,
                            final ResourceKey got,
                            final RootStorage storage) {
        final long wantedAmount = state.getRequestedAmount(slot);
        final long currentAmount = state.getExportedAmount(slot);
        final long difference = wantedAmount - currentAmount;
        if (difference > 0) {
            extractMoreFromStorage(state, slot, got, difference, storage);
        } else if (difference < 0) {
            insertOverflowToStorage(state, slot, got, difference, storage);
        }
    }

    private void clearSlot(final InterfaceExportState state,
                           final int slot,
                           final ResourceKey got,
                           final RootStorage storage) {
        final long currentAmount = state.getExportedAmount(slot);
        final long inserted = storage.insert(
            got,
            Math.min(currentAmount, transferQuotaProvider.applyAsLong(got)),
            Action.EXECUTE,
            actor
        );
        if (inserted == 0) {
            updateResult(slot, InterfaceTransferResult.STORAGE_DOES_NOT_ACCEPT_RESOURCE);
            return;
        }
        state.shrinkExportedAmount(slot, inserted);
        final boolean empty = state.getExportedAmount(slot) == 0;
        final boolean stillWantSomething = state.getRequestedResource(slot) != null;
        updateResult(slot, empty && !stillWantSomething ? null : InterfaceTransferResult.EXPORTED);
    }

    private void updateEmptySlot(final InterfaceExportState state,
                                 final int slot,
                                 final ResourceKey resource,
                                 final RootStorage storage) {
        final long wantedAmount = state.getRequestedAmount(slot);
        final long correctedAmount = Math.min(transferQuotaProvider.applyAsLong(resource), wantedAmount);
        final Collection<ResourceKey> candidates = state.expandExportCandidates(storage, resource);
        for (final ResourceKey candidate : candidates) {
            final long extracted = storage.extract(candidate, correctedAmount, Action.EXECUTE, actor);
            if (extracted > 0) {
                state.setExportSlot(slot, candidate, extracted);
                updateResult(slot, InterfaceTransferResult.EXPORTED);
                return;
            }
        }
        updateResult(slot, autocraft(slot, resource, correctedAmount));
    }

    private void extractMoreFromStorage(final InterfaceExportState state,
                                        final int slot,
                                        final ResourceKey resource,
                                        final long amount,
                                        final RootStorage storage) {
        final long correctedAmount = Math.min(transferQuotaProvider.applyAsLong(resource), amount);
        final long extracted = storage.extract(resource, correctedAmount, Action.EXECUTE, actor);
        if (extracted == 0) {
            updateResult(slot, autocraft(slot, resource, correctedAmount));
            return;
        }
        state.growExportedAmount(slot, extracted);
        updateResult(slot, InterfaceTransferResult.EXPORTED);
    }

    private void insertOverflowToStorage(final InterfaceExportState state,
                                         final int slot,
                                         final ResourceKey resource,
                                         final long amount,
                                         final RootStorage storage) {
        final long correctedAmount = Math.min(transferQuotaProvider.applyAsLong(resource), Math.abs(amount));
        final long inserted = storage.insert(resource, correctedAmount, Action.EXECUTE, actor);
        if (inserted == 0) {
            updateResult(slot, InterfaceTransferResult.STORAGE_DOES_NOT_ACCEPT_RESOURCE);
            return;
        }
        state.shrinkExportedAmount(slot, inserted);
        updateResult(slot, InterfaceTransferResult.EXPORTED);
    }

    private void updateResult(final int slot, @Nullable final InterfaceTransferResult result) {
        if (lastResults == null) {
            return;
        }
        lastResults[slot] = result;
    }

    @Nullable
    public InterfaceTransferResult getLastResult(final int slot) {
        if (lastResults == null) {
            return null;
        }
        return lastResults[slot];
    }

    private InterfaceTransferResult autocraft(final int slot, final ResourceKey resource, final long amount) {
        if (!autocraftingTasks.isEnabled() || network == null) {
            return InterfaceTransferResult.RESOURCE_MISSING;
        }
        if (network.getComponent(AutocraftingNetworkComponent.class).getPatternsByOutput(resource).isEmpty()) {
            return InterfaceTransferResult.RESOURCE_MISSING;
        }
        final InterfaceAutocraftingTask task = new InterfaceAutocraftingTask(slot, resource);
        return autocraftingTasks.ensureRunning(network, resource, amount, actor, task)
            ? InterfaceTransferResult.AUTOCRAFTING_STARTED
            : InterfaceTransferResult.AUTOCRAFTING_MISSING_RESOURCES;
    }

    private long insertAutocraftingOutput(final InterfaceAutocraftingTask task,
                                          final ResourceKey resource,
                                          final long amount) {
        if (exportState == null
            || !isActive()
            || !task.resource().equals(resource)
            || task.slot() >= exportState.getSlots()) {
            return 0;
        }
        final int slot = task.slot();
        final ResourceKey exported = exportState.getExportedResource(slot);
        if (!resource.equals(exportState.getRequestedResource(slot))
            || (exported != null && !exported.equals(resource))) {
            return 0;
        }
        final long neededAmount = exportState.getRequestedAmount(slot) - exportState.getExportedAmount(slot);
        final long inserted = Math.min(amount, neededAmount);
        if (inserted <= 0) {
            return 0;
        }
        if (exported == null) {
            exportState.setExportSlot(slot, resource, inserted);
        } else {
            exportState.growExportedAmount(slot, inserted);
        }
        updateResult(slot, InterfaceTransferResult.EXPORTED);
        return inserted;
    }
}
