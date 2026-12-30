package com.refinedmods.refinedstorage.api.network.impl.node.iface;

import com.refinedmods.refinedstorage.api.autocrafting.task.TaskActor;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.autocrafting.AutocraftingNetworkComponent;
import com.refinedmods.refinedstorage.api.network.impl.autocrafting.TimeoutableCancellationToken;
import com.refinedmods.refinedstorage.api.network.impl.node.ConfigurableEnergyNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.externalstorage.ExposedExternalStorage;
import com.refinedmods.refinedstorage.api.network.impl.node.iface.externalstorage.InterfaceExternalStorageProvider;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeActor;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeType;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.resource.list.MutableResourceList;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.Storage;
import com.refinedmods.refinedstorage.api.storage.root.RootStorage;
import com.refinedmods.refinedstorage.api.storage.root.RootStorageListener;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ToLongFunction;

import org.jspecify.annotations.Nullable;

public class InterfaceNetworkNode extends ConfigurableEnergyNetworkNode {
    private final Actor actor = new NetworkNodeActor(this);
    private final Map<TaskId, InterfaceAutocraftingTask> autocraftingTasks = new LinkedHashMap<>();
    private final AutocraftingOutputListener autocraftingOutputListener = new AutocraftingOutputListener();
    private Runnable autocraftingTasksListener = () -> {
    };
    @Nullable
    private InterfaceExportState exportState;
    @Nullable
    private InterfaceTransferResult @Nullable [] lastResults;
    private ToLongFunction<ResourceKey> transferQuotaProvider = _ -> Long.MAX_VALUE;
    private boolean autocrafting;

    public InterfaceNetworkNode(final NetworkNodeType type, final long energyUsage) {
        super(type, energyUsage);
    }

    @Override
    public void setNetwork(@Nullable final Network network) {
        if (this.network != null) {
            this.network.getComponent(StorageNetworkComponent.class).removeListener(autocraftingOutputListener);
        }
        super.setNetwork(network);
        if (this.network != null) {
            this.network.getComponent(StorageNetworkComponent.class).addListener(autocraftingOutputListener);
        }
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
        this.autocrafting = autocrafting;
    }

    public Map<TaskId, InterfaceAutocraftingTask> getAutocraftingTasks() {
        return Collections.unmodifiableMap(autocraftingTasks);
    }

    public void setAutocraftingTasks(final Map<TaskId, InterfaceAutocraftingTask> autocraftingTasks) {
        this.autocraftingTasks.clear();
        this.autocraftingTasks.putAll(autocraftingTasks);
    }

    public void setAutocraftingTasksListener(final Runnable autocraftingTasksListener) {
        this.autocraftingTasksListener = autocraftingTasksListener;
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
        if (!autocrafting || network == null) {
            return InterfaceTransferResult.RESOURCE_MISSING;
        }
        final AutocraftingNetworkComponent component = network.getComponent(AutocraftingNetworkComponent.class);
        if (component.getPatternsByOutput(resource).isEmpty()) {
            return InterfaceTransferResult.RESOURCE_MISSING;
        }
        if (autocraftingTasks.keySet().removeIf(taskId -> !component.hasTask(taskId))) {
            autocraftingTasksListener.run();
        }
        final InterfaceAutocraftingTask task = new InterfaceAutocraftingTask(slot, resource);
        if (autocraftingTasks.containsValue(task)) {
            return InterfaceTransferResult.AUTOCRAFTING_STARTED;
        }
        return component.startTaskForCraftableAmount(resource, amount, actor, new TimeoutableCancellationToken())
            .map(taskId -> {
                autocraftingTasks.put(taskId, task);
                autocraftingTasksListener.run();
                return InterfaceTransferResult.AUTOCRAFTING_STARTED;
            })
            .orElse(InterfaceTransferResult.AUTOCRAFTING_MISSING_RESOURCES);
    }

    private class AutocraftingOutputListener implements RootStorageListener {
        @Override
        public long beforeInsert(final ResourceKey resource, final long amount, final Actor insertingActor) {
            if (exportState == null
                || !isActive()
                || !(insertingActor instanceof TaskActor(final TaskId taskId))) {
                return 0;
            }
            final InterfaceAutocraftingTask task = autocraftingTasks.get(taskId);
            if (task == null || !task.resource().equals(resource) || task.slot() >= exportState.getSlots()) {
                return 0;
            }
            return insertIntoSlot(exportState, task.slot(), resource, amount);
        }

        private long insertIntoSlot(final InterfaceExportState state,
                                    final int slot,
                                    final ResourceKey resource,
                                    final long amount) {
            final ResourceKey exported = state.getExportedResource(slot);
            if (!resource.equals(state.getRequestedResource(slot))
                || (exported != null && !exported.equals(resource))) {
                return 0;
            }
            final long inserted = Math.min(amount, state.getRequestedAmount(slot) - state.getExportedAmount(slot));
            if (inserted <= 0) {
                return 0;
            }
            if (exported == null) {
                state.setExportSlot(slot, resource, inserted);
            } else {
                state.growExportedAmount(slot, inserted);
            }
            updateResult(slot, InterfaceTransferResult.EXPORTED);
            return inserted;
        }

        @Override
        public void changed(final MutableResourceList.OperationResult change) {
        }
    }
}
