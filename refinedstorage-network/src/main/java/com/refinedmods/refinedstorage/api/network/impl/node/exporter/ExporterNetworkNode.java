package com.refinedmods.refinedstorage.api.network.impl.node.exporter;

import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.autocrafting.AutocraftingNetworkComponent;
import com.refinedmods.refinedstorage.api.network.impl.autocrafting.OwnedAutocraftingTasks;
import com.refinedmods.refinedstorage.api.network.impl.node.ConfigurableEnergyNetworkNode;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeActor;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeType;
import com.refinedmods.refinedstorage.api.network.node.SchedulingMode;
import com.refinedmods.refinedstorage.api.network.node.exporter.ExporterTransferStrategy;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.TransferHelper;
import com.refinedmods.refinedstorage.api.storage.root.RootStorage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import org.jspecify.annotations.Nullable;

public class ExporterNetworkNode extends ConfigurableEnergyNetworkNode {
    private final Actor actor = new NetworkNodeActor(this);
    private final List<ExporterTask> tasks = new ArrayList<>();
    private final OwnedAutocraftingTasks<ResourceKey> autocraftingTasks =
        new OwnedAutocraftingTasks<>(this::insertAutocraftingOutput);
    private BiFunction<RootStorage, ResourceKey, Collection<ResourceKey>> expander =
        (_, resource) -> Collections.singletonList(resource);
    @Nullable
    private ExporterTransferStrategy transferStrategy;
    @Nullable
    private SchedulingMode schedulingMode;

    public ExporterNetworkNode(final NetworkNodeType type, final long energyUsage) {
        super(type, energyUsage);
    }

    @Override
    public void setNetwork(@Nullable final Network network) {
        super.setNetwork(network);
        autocraftingTasks.setNetwork(network);
    }

    public void setTransferStrategy(final ExporterTransferStrategy transferStrategy) {
        this.transferStrategy = transferStrategy;
    }

    public void setExpander(final BiFunction<RootStorage, ResourceKey, Collection<ResourceKey>> expander) {
        this.expander = expander;
    }

    public void setSchedulingMode(@Nullable final SchedulingMode schedulingMode) {
        this.schedulingMode = schedulingMode;
    }

    public void setAutocrafting(final boolean autocrafting) {
        autocraftingTasks.setEnabled(autocrafting);
    }

    public Map<TaskId, ResourceKey> getAutocraftingTasks() {
        return autocraftingTasks.getAll();
    }

    public void setAutocraftingTasks(final Map<TaskId, ResourceKey> autocraftingTasks) {
        this.autocraftingTasks.setAll(autocraftingTasks);
    }

    public void setAutocraftingTasksListener(final Runnable autocraftingTasksListener) {
        this.autocraftingTasks.setChangeListener(autocraftingTasksListener);
    }

    private long insertAutocraftingOutput(final ResourceKey filter, final ResourceKey resource, final long amount) {
        if (transferStrategy == null || !isActive()) {
            return 0;
        }
        if (!resource.equals(filter) || !isFiltered(filter)) {
            return 0;
        }
        final long neededAmount = Math.min(amount, transferStrategy.getAutocraftingAmount(resource));
        if (neededAmount <= 0) {
            return 0;
        }
        return transferStrategy.insert(resource, neededAmount, Action.EXECUTE, actor);
    }

    private boolean isFiltered(final ResourceKey resource) {
        return tasks.stream().anyMatch(task -> task.filter.equals(resource));
    }

    @Override
    public void doWork() {
        super.doWork();
        if (network == null || !isActive() || schedulingMode == null) {
            return;
        }
        schedulingMode.execute(tasks);
    }

    public @Nullable Result getLastResult(final int filterIndex) {
        return tasks.get(filterIndex).lastResult;
    }

    public void setFilters(final List<ResourceKey> filters) {
        final List<ExporterTask> updatedTasks = new ArrayList<>();
        for (int i = 0; i < filters.size(); ++i) {
            final ResourceKey filter = filters.get(i);
            final Result lastResult = (i < tasks.size() && tasks.get(i).filter.equals(filter))
                ? tasks.get(i).lastResult
                : null;
            final ExporterTask task = new ExporterTask(filter, lastResult);
            updatedTasks.add(task);
        }
        tasks.clear();
        tasks.addAll(updatedTasks);
    }

    class ExporterTask implements SchedulingMode.ScheduledTask {
        private final ResourceKey filter;
        private @Nullable Result lastResult;

        ExporterTask(final ResourceKey filter, final @Nullable Result lastResult) {
            this.filter = filter;
            this.lastResult = lastResult;
        }

        @Override
        public boolean run() {
            if (transferStrategy == null || network == null) {
                return false;
            }
            this.lastResult = transfer(transferStrategy, network);
            return lastResult == Result.EXPORTED;
        }

        private Result transfer(final ExporterTransferStrategy strategy, final Network network) {
            final RootStorage rootStorage = network.getComponent(StorageNetworkComponent.class);
            final long amount = strategy.getTransferQuota(filter);
            if (amount <= 0) {
                return Result.SKIPPED;
            }
            for (final ResourceKey expandedResource : expander.apply(rootStorage, filter)) {
                final long extractedSimulated = rootStorage.extract(expandedResource, amount, Action.SIMULATE, actor);
                if (extractedSimulated == 0) {
                    continue;
                }
                final long insertedSimulated = strategy.insert(expandedResource, extractedSimulated, Action.SIMULATE,
                    actor);
                if (insertedSimulated <= 0) {
                    return Result.DESTINATION_DOES_NOT_ACCEPT;
                }
                final long extracted = rootStorage.extract(expandedResource, insertedSimulated, Action.EXECUTE, actor);
                if (extracted == 0) {
                    continue;
                }
                final long inserted = strategy.insert(expandedResource, extracted, Action.EXECUTE, actor);
                final long leftover = extracted - inserted;
                if (leftover > 0) {
                    TransferHelper.handleLeftover(expandedResource, actor, rootStorage, leftover);
                }
                return Result.EXPORTED;
            }
            return autocraft(strategy, network);
        }

        private Result autocraft(final ExporterTransferStrategy strategy, final Network network) {
            if (!autocraftingTasks.isEnabled() || network.getComponent(AutocraftingNetworkComponent.class)
                .getPatternsByOutput(filter).isEmpty()) {
                return Result.RESOURCE_MISSING;
            }
            final long acceptedAmount = getAcceptedAmount(strategy, strategy.getAutocraftingAmount(filter));
            if (acceptedAmount <= 0) {
                return Result.DESTINATION_DOES_NOT_ACCEPT;
            }
            return autocraftingTasks.ensureRunning(network, filter, acceptedAmount, actor, filter)
                ? Result.AUTOCRAFTING_STARTED
                : Result.AUTOCRAFTING_MISSING_RESOURCES;
        }

        private long getAcceptedAmount(final ExporterTransferStrategy strategy, final long amount) {
            if (amount <= 0) {
                return 0;
            }
            return strategy.insert(filter, amount, Action.SIMULATE, actor);
        }
    }

    public enum Result {
        DESTINATION_DOES_NOT_ACCEPT,
        EXPORTED,
        SKIPPED,
        RESOURCE_MISSING,
        AUTOCRAFTING_STARTED,
        AUTOCRAFTING_MISSING_RESOURCES
    }
}
