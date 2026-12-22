package com.refinedmods.refinedstorage.common.grid.view.pin;

import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.resource.repository.ResourceRepositoryMapper;
import com.refinedmods.refinedstorage.common.api.grid.view.GridResource;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;

public class PinManager {
    private final PinRepository repository;
    private final ResourceRepositoryMapper<GridResource> mapper;
    private final List<Pin> pins = new ArrayList<>();
    private final List<Pin> pinsView = Collections.unmodifiableList(pins);
    private final Map<ResourceKey, Set<TaskId>> currentlyAutocrafting = new HashMap<>();
    private final Set<ResourceKey> resourcesToPurge = new HashSet<>();
    private final BooleanSupplier manualPinsEnabled;
    private final BooleanSupplier automaticAutocraftingPinsEnabled;

    public PinManager(final PinRepository repository,
                      final ResourceRepositoryMapper<GridResource> mapper,
                      final BooleanSupplier manualPinsEnabled,
                      final BooleanSupplier automaticAutocraftingPinsEnabled) {
        this.repository = repository;
        pins.addAll(repository.loadAll());
        this.mapper = mapper;
        this.manualPinsEnabled = manualPinsEnabled;
        this.automaticAutocraftingPinsEnabled = automaticAutocraftingPinsEnabled;
    }

    public boolean isManualPinsEnabled() {
        return manualPinsEnabled.getAsBoolean();
    }

    public void add(final int index, final GridResource gridResource) {
        if (!isManualPinsEnabled() || contains(gridResource)) {
            return;
        }
        pins.add(index, new Pin(gridResource, true));
        repository.saveAll(pins);
    }

    public void loadAutocrafting(final Map<PlatformResourceKey, Set<TaskId>> current) {
        purgeAutocraftingPins();
        final Set<ResourceKey> remainingResources = new HashSet<>(currentlyAutocrafting.keySet());
        currentlyAutocrafting.clear();
        current.forEach((resource, taskIds) -> currentlyAutocrafting.put(resource, new HashSet<>(taskIds)));
        remainingResources.removeAll(current.keySet());
        resourcesToPurge.addAll(remainingResources);
        currentlyAutocrafting.keySet().forEach(this::tryAddAutocraftingPin);
    }

    public void addAutocraftingTask(final PlatformResourceKey resource, final TaskId taskId) {
        currentlyAutocrafting.computeIfAbsent(resource, _ -> new HashSet<>()).add(taskId);
        tryAddAutocraftingPin(resource);
    }

    public void removeAutocraftingTask(final TaskId id) {
        // Keep the (possibly now empty) set so the next loadAutocrafting() can detect the resource is no longer
        // active and mark its pin for the deferred purge.
        currentlyAutocrafting.forEach((_, taskIds) -> taskIds.remove(id));
    }

    private void purgeAutocraftingPins() {
        pins.removeIf(pin -> !pin.manual() && resourcesToPurge.contains(pin.gridResource().getAutocraftingResource()));
        resourcesToPurge.clear();
    }

    private void tryAddAutocraftingPin(final ResourceKey resource) {
        if (!automaticAutocraftingPinsEnabled.getAsBoolean() || contains(resource)) {
            return;
        }
        final GridResource gridResource = mapper.apply(resource);
        pins.add(new Pin(gridResource, false));
    }

    public Pin remove(final int index) {
        final Pin removed = pins.remove(index);
        repository.saveAll(pins);
        return removed;
    }

    public List<Pin> getAll() {
        return pinsView;
    }

    public Set<TaskId> getAutocraftingTasks(final ResourceKey resource) {
        return currentlyAutocrafting.getOrDefault(resource, Collections.emptySet());
    }

    public boolean contains(final GridResource gridResource) {
        return pins.stream().anyMatch(pin -> pin.is(gridResource));
    }

    private boolean contains(final ResourceKey resource) {
        return pins.stream().anyMatch(pin -> Objects.equals(pin.gridResource().getAutocraftingResource(), resource));
    }
}
