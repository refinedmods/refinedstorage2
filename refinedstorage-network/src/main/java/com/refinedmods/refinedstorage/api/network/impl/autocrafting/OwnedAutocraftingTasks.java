package com.refinedmods.refinedstorage.api.network.impl.autocrafting;

import com.refinedmods.refinedstorage.api.autocrafting.task.TaskActor;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.autocrafting.AutocraftingNetworkComponent;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.resource.list.MutableResourceList;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.root.RootStorageListener;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;

public class OwnedAutocraftingTasks<T> {
    private final Map<TaskId, T> tasks = new LinkedHashMap<>();
    private final OutputListener outputListener = new OutputListener();
    private final OutputHandler<T> outputHandler;
    private Runnable changeListener = () -> {
    };
    @Nullable
    private Network currentNetwork;
    private boolean enabled;

    public OwnedAutocraftingTasks(final OutputHandler<T> outputHandler) {
        this.outputHandler = outputHandler;
    }

    public void setNetwork(@Nullable final Network newNetwork) {
        if (enabled) {
            removeOutputListener();
        }
        this.currentNetwork = newNetwork;
        if (enabled) {
            addOutputListener();
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(final boolean enabled) {
        if (this.enabled == enabled) {
            return;
        }
        this.enabled = enabled;
        if (enabled) {
            addOutputListener();
        } else {
            removeOutputListener();
        }
    }

    private void addOutputListener() {
        if (currentNetwork != null) {
            currentNetwork.getComponent(StorageNetworkComponent.class).addListener(outputListener);
        }
    }

    private void removeOutputListener() {
        if (currentNetwork != null) {
            currentNetwork.getComponent(StorageNetworkComponent.class).removeListener(outputListener);
        }
    }

    public boolean ensureRunning(final Network network,
                                 final ResourceKey resource,
                                 final long amount,
                                 final Actor actor,
                                 final T task) {
        final AutocraftingNetworkComponent autocrafting = network.getComponent(AutocraftingNetworkComponent.class);
        if (tasks.keySet().removeIf(taskId -> !autocrafting.hasTask(taskId))) {
            changeListener.run();
        }
        if (tasks.containsValue(task)) {
            return true;
        }
        return autocrafting.startTaskForCraftableAmount(resource, amount, actor, new TimeoutableCancellationToken())
            .map(taskId -> {
                tasks.put(taskId, task);
                changeListener.run();
                return true;
            })
            .orElse(false);
    }

    public Map<TaskId, T> getAll() {
        return Collections.unmodifiableMap(tasks);
    }

    public void setAll(final Map<TaskId, T> restoredTasks) {
        tasks.clear();
        tasks.putAll(restoredTasks);
    }

    public void setChangeListener(final Runnable changeListener) {
        this.changeListener = changeListener;
    }

    @FunctionalInterface
    public interface OutputHandler<T> {
        long handle(T task, ResourceKey resource, long amount);
    }

    private class OutputListener implements RootStorageListener {
        @Override
        public long beforeInsert(final ResourceKey resource, final long amount, final Actor insertingActor) {
            if (!(insertingActor instanceof TaskActor(final TaskId taskId))) {
                return 0;
            }
            final T task = tasks.get(taskId);
            if (task == null) {
                return 0;
            }
            return outputHandler.handle(task, resource, amount);
        }

        @Override
        public void changed(final MutableResourceList.OperationResult change) {
        }
    }
}
