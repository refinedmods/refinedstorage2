package com.refinedmods.refinedstorage.api.network.autocrafting;

import com.refinedmods.refinedstorage.api.autocrafting.Pattern;
import com.refinedmods.refinedstorage.api.autocrafting.calculation.CancellationToken;
import com.refinedmods.refinedstorage.api.autocrafting.preview.PreviewProvider;
import com.refinedmods.refinedstorage.api.autocrafting.status.TaskStatusProvider;
import com.refinedmods.refinedstorage.api.autocrafting.task.ExternalPatternSinkId;
import com.refinedmods.refinedstorage.api.autocrafting.task.ExternalPatternSinkProvider;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.network.NetworkComponent;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.apiguardian.api.API;
import org.jspecify.annotations.Nullable;

@API(status = API.Status.STABLE, since = "2.0.0-milestone.4.8")
public interface AutocraftingNetworkComponent
    extends NetworkComponent, PreviewProvider, TaskStatusProvider, ExternalPatternSinkProvider {
    void addListener(PatternListener listener);

    void removeListener(PatternListener listener);

    Set<Pattern> getPatterns();

    List<Pattern> getPatternsByOutput(ResourceKey output);

    Set<ResourceKey> getOutputs();

    boolean contains(AutocraftingNetworkComponent component);

    @Nullable
    PatternProvider getProviderByPattern(Pattern pattern);

    @Nullable
    PatternProvider getProviderById(ExternalPatternSinkId id);

    EnsureResult ensureTask(ResourceKey resource, long amount, Actor actor, CancellationToken cancellationToken);

    @API(status = API.Status.STABLE, since = "3.7.0")
    Optional<TaskId> startTaskForCraftableAmount(ResourceKey resource,
                                                 long amount,
                                                 Actor actor,
                                                 CancellationToken cancellationToken);

    @API(status = API.Status.STABLE, since = "3.7.0")
    boolean hasTask(TaskId taskId);

    enum EnsureResult {
        MISSING_RESOURCES,
        TASK_ALREADY_RUNNING,
        TASK_CREATED
    }
}
