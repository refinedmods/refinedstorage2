package com.refinedmods.refinedstorage.common.constructordestructor;

import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.autocrafting.AutocraftingNetworkComponent;
import com.refinedmods.refinedstorage.api.network.impl.autocrafting.OwnedAutocraftingTasks;
import com.refinedmods.refinedstorage.api.network.impl.node.ConfigurableEnergyNetworkNode;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeActor;
import com.refinedmods.refinedstorage.api.network.node.SchedulingMode;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.root.RootStorage;
import com.refinedmods.refinedstorage.common.api.constructordestructor.ConstructorStrategy;
import com.refinedmods.refinedstorage.common.support.network.PlatformNetworkNodeTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

public class ConstructorNetworkNode extends ConfigurableEnergyNetworkNode {
    private final Actor actor = new NetworkNodeActor(this);
    private final List<ConstructorTask> tasks = new ArrayList<>();
    private final OwnedAutocraftingTasks<ResourceKey> autocraftingTasks =
        new OwnedAutocraftingTasks<>(this::applyAutocraftingOutput);

    @Nullable
    private Supplier<Player> playerProvider;
    @Nullable
    private ConstructorStrategy strategy;
    @Nullable
    private SchedulingMode schedulingMode;

    ConstructorNetworkNode(final long energyUsage) {
        super(PlatformNetworkNodeTypes.CONSTRUCTOR, energyUsage);
    }

    @Override
    public void setNetwork(@Nullable final Network network) {
        super.setNetwork(network);
        autocraftingTasks.setNetwork(network);
    }

    @Override
    public void doWork() {
        super.doWork();
        if (network == null || !isActive() || schedulingMode == null) {
            return;
        }
        schedulingMode.execute(tasks);
    }

    void setPlayerProvider(@Nullable final Supplier<Player> playerSupplier) {
        this.playerProvider = playerSupplier;
    }

    void setSchedulingMode(@Nullable final SchedulingMode schedulingMode) {
        this.schedulingMode = schedulingMode;
    }

    void setFilters(final List<ResourceKey> filters) {
        final List<ConstructorTask> updatedTasks = new ArrayList<>();
        for (int i = 0; i < filters.size(); ++i) {
            final ResourceKey filter = filters.get(i);
            final Result lastResult = (i < tasks.size() && tasks.get(i).filter.equals(filter))
                ? tasks.get(i).lastResult
                : null;
            final ConstructorTask task = new ConstructorTask(filter, lastResult);
            updatedTasks.add(task);
        }
        tasks.clear();
        tasks.addAll(updatedTasks);
    }

    void setStrategy(@Nullable final ConstructorStrategy strategy) {
        this.strategy = strategy;
    }

    void setAutocrafting(final boolean autocrafting) {
        autocraftingTasks.setEnabled(autocrafting);
    }

    Map<TaskId, ResourceKey> getAutocraftingTasks() {
        return autocraftingTasks.getAll();
    }

    void setAutocraftingTasks(final Map<TaskId, ResourceKey> tasksById) {
        autocraftingTasks.setAll(tasksById);
    }

    void setAutocraftingTasksListener(final Runnable listener) {
        autocraftingTasks.setChangeListener(listener);
    }

    public @Nullable Result getLastResult(final int filterIndex) {
        return tasks.get(filterIndex).lastResult;
    }

    private boolean isFiltered(final ResourceKey resource) {
        return tasks.stream().anyMatch(task -> task.filter.equals(resource));
    }

    private long applyAutocraftingOutput(final ResourceKey filter, final ResourceKey resource, final long amount) {
        if (strategy == null || playerProvider == null || !isActive()) {
            return 0;
        }
        if (!resource.equals(filter) || !isFiltered(filter)) {
            return 0;
        }
        final long quota = strategy.getTransferQuota(resource);
        if (quota <= 0) {
            return 0;
        }
        return strategy.apply(resource, Math.min(amount, quota), actor, playerProvider.get());
    }

    public enum Result {
        SKIPPED,
        SUCCESS,
        RESOURCE_MISSING,
        AUTOCRAFTING_STARTED,
        AUTOCRAFTING_MISSING_RESOURCES
    }

    private class ConstructorTask implements SchedulingMode.ScheduledTask {
        private final ResourceKey filter;
        private @Nullable Result lastResult;

        private ConstructorTask(final ResourceKey filter, final @Nullable Result lastResult) {
            this.filter = filter;
            this.lastResult = lastResult;
        }

        @Override
        public boolean run() {
            if (strategy == null || network == null || playerProvider == null) {
                return false;
            }
            this.lastResult = construct(strategy, network, playerProvider.get());
            return lastResult == Result.SUCCESS;
        }

        private Result construct(final ConstructorStrategy constructorStrategy,
                                 final Network currentNetwork,
                                 final Player player) {
            final long quota = constructorStrategy.getTransferQuota(filter);
            if (quota <= 0) {
                return Result.SKIPPED;
            }
            return extractAndApply(constructorStrategy, currentNetwork, player, quota);
        }

        private Result extractAndApply(final ConstructorStrategy constructorStrategy,
                                       final Network currentNetwork,
                                       final Player player,
                                       final long quota) {
            final RootStorage rootStorage = currentNetwork.getComponent(StorageNetworkComponent.class);
            final long extracted = rootStorage.extract(filter, quota, Action.SIMULATE, actor);
            final long used = extracted > 0 ? constructorStrategy.apply(filter, extracted, actor, player) : 0;
            if (used > 0) {
                rootStorage.extract(filter, used, Action.EXECUTE, actor);
                return Result.SUCCESS;
            }
            if (extracted < quota) {
                return autocraft(currentNetwork, quota);
            }
            return Result.SKIPPED;
        }

        private Result autocraft(final Network currentNetwork, final long amount) {
            final AutocraftingNetworkComponent component =
                currentNetwork.getComponent(AutocraftingNetworkComponent.class);
            if (!autocraftingTasks.isEnabled() || component.getPatternsByOutput(filter).isEmpty()) {
                return Result.RESOURCE_MISSING;
            }
            return autocraftingTasks.ensureRunning(currentNetwork, filter, amount, actor, filter)
                ? Result.AUTOCRAFTING_STARTED
                : Result.AUTOCRAFTING_MISSING_RESOURCES;
        }
    }
}
