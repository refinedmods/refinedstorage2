package com.refinedmods.refinedstorage.api.network.impl.autocrafting;

import com.refinedmods.refinedstorage.api.autocrafting.status.TaskStatus;
import com.refinedmods.refinedstorage.api.autocrafting.task.ExternalPatternSinkProvider;
import com.refinedmods.refinedstorage.api.autocrafting.task.StepBehavior;
import com.refinedmods.refinedstorage.api.autocrafting.task.Task;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskListener;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskState;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.autocrafting.AutocraftingNetworkComponent;
import com.refinedmods.refinedstorage.api.network.autocrafting.ParentContainer;
import com.refinedmods.refinedstorage.api.network.autocrafting.PatternProvider;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.resource.list.MutableResourceList;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.root.RootStorageListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TaskContainer {
    private static final Logger LOGGER = LoggerFactory.getLogger(TaskContainer.class);

    private final PatternProvider patternProvider;
    private final List<Task> tasks = new CopyOnWriteArrayList<>();
    private final List<Task> tasksView = Collections.unmodifiableList(tasks);
    private final Set<ParentContainer> parents = new HashSet<>();
    private final Map<Task, TaskStorageListener> storageListeners = new HashMap<>();
    @Nullable
    private TaskContainerListener changeListener;

    public TaskContainer(final PatternProvider patternProvider) {
        this.patternProvider = patternProvider;
    }

    public void setChangeListener(@Nullable final TaskContainerListener changeListener) {
        this.changeListener = changeListener;
    }

    public List<Task> getAll() {
        return tasksView;
    }

    public List<TaskStatus> getStatuses() {
        return tasks.stream().map(Task::getStatus).toList();
    }

    public void onRemovedFromContainer(final ParentContainer parent) {
        tasks.forEach(parent::taskRemoved);
        parents.remove(parent);
    }

    public void onAddedIntoContainer(final ParentContainer parent) {
        tasks.forEach(task -> parent.taskAdded(patternProvider, task));
        parents.add(parent);
    }

    public void add(final Task task, final List<StorageNetworkComponent> storages) {
        tasks.add(task);
        storageListeners.put(task, new TaskStorageListener(task));
        storages.forEach(storage -> attach(task, storage));
        notifyChanged();
    }

    public void cancel(final TaskId id) {
        for (final Task task : tasks) {
            if (task.getId().equals(id)) {
                task.cancel();
                notifyChanged();
                return;
            }
        }
        throw new IllegalArgumentException("Task %s not found".formatted(id));
    }

    public void attachAll(final StorageNetworkComponent storage) {
        tasks.forEach(task -> attach(task, storage));
    }

    public void detachAll(final StorageNetworkComponent storage) {
        tasks.forEach(task -> detach(task, storage));
    }

    private void attach(final Task task, final StorageNetworkComponent storage) {
        storageListeners.get(task).attachTo(storage);
    }

    private void detach(final Task task, final StorageNetworkComponent storage) {
        storageListeners.get(task).detachFrom(storage);
    }

    public void step(final Network network, final StepBehavior stepBehavior, final TaskListener listener) {
        final StorageNetworkComponent storage = network.getComponent(StorageNetworkComponent.class);
        final ExternalPatternSinkProvider sinkProvider = network.getComponent(AutocraftingNetworkComponent.class);
        final List<Task> completedTasks = new ArrayList<>();
        for (final Task task : tasks) {
            if (step(task, storage, sinkProvider, stepBehavior, listener)) {
                completedTasks.add(task);
            }
        }
        tasks.removeAll(completedTasks);
        completedTasks.forEach(storageListeners::remove);
    }

    private boolean step(final Task task,
                         final StorageNetworkComponent storage,
                         final ExternalPatternSinkProvider sinkProvider,
                         final StepBehavior stepBehavior,
                         final TaskListener listener) {
        boolean changed;
        boolean completed;
        try {
            changed = task.step(storage, sinkProvider, stepBehavior, listener);
            completed = task.getState() == TaskState.COMPLETED;
        } catch (final Exception e) {
            LOGGER.error("Exception while stepping task {} {}, removing task", task.getResource(), task.getAmount(), e);
            changed = false;
            completed = true;
        }
        if (completed) {
            storageListeners.get(task).detachFromAll();
            parents.forEach(parent -> parent.taskCompleted(task));
            notifyChanged();
        } else if (changed) {
            parents.forEach(parent -> parent.taskChanged(task));
            notifyChanged();
        }
        return completed;
    }

    public long getAmount(final ResourceKey resource) {
        return tasks.stream()
            .filter(task -> task.getResource().equals(resource))
            .mapToLong(Task::getAmount)
            .sum();
    }

    private void notifyChanged() {
        if (changeListener != null) {
            changeListener.tasksChanged();
        }
    }

    private class TaskStorageListener implements RootStorageListener {
        private final Task task;
        private final Set<StorageNetworkComponent> attachedStorages = new HashSet<>();

        private TaskStorageListener(final Task task) {
            this.task = task;
        }

        private void attachTo(final StorageNetworkComponent storage) {
            if (attachedStorages.add(storage)) {
                storage.addListener(this);
            }
        }

        private void detachFrom(final StorageNetworkComponent storage) {
            if (attachedStorages.remove(storage)) {
                storage.removeListener(this);
            }
        }

        private void detachFromAll() {
            attachedStorages.forEach(storage -> storage.removeListener(this));
            attachedStorages.clear();
        }

        @Override
        public long beforeInsert(final ResourceKey resource, final long amount, final Actor actor) {
            return notifyChangedIfReceived(task.beforeInsert(resource, amount, actor));
        }

        @Override
        public long afterInsert(final ResourceKey resource, final long amount) {
            return notifyChangedIfReceived(task.afterInsert(resource, amount));
        }

        @Override
        public void changed(final MutableResourceList.OperationResult change) {
            task.changed(change);
        }

        private long notifyChangedIfReceived(final long received) {
            if (received > 0) {
                notifyChanged();
            }
            return received;
        }
    }
}
