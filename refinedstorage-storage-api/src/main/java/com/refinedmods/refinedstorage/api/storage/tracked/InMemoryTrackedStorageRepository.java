package com.refinedmods.refinedstorage.api.storage.tracked;

import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;

import org.apiguardian.api.API;

@API(status = API.Status.STABLE, since = "2.0.0-milestone.1.4")
public class InMemoryTrackedStorageRepository implements TrackedStorageRepository {
    protected final Map<Class<? extends Actor>, Map<ResourceKey, TrackedResource>> trackedResourcesByActorType =
        new HashMap<>();

    @Override
    public void update(final ResourceKey resource, final Actor actor, final long time) {
        final Map<ResourceKey, TrackedResource> resourceMap = trackedResourcesByActorType.computeIfAbsent(
            actor.getClass(),
            k -> new HashMap<>()
        );
        final TrackedResource existing = resourceMap.get(resource);
        if (existing == null) {
            resourceMap.put(resource, new TrackedResource(actor.getName(), time));
        } else {
            existing.update(actor.getName(), time);
        }
    }

    @Override
    public Optional<TrackedResource> findTrackedResourceByActorType(final ResourceKey resource,
                                                                    final Class<? extends Actor> actorType) {
        final Map<ResourceKey, TrackedResource> resources = trackedResourcesByActorType.get(actorType);
        if (resources != null) {
            return Optional.ofNullable(resources.get(resource));
        }
        return Optional.empty();
    }

    @Override
    public void collectTrackedResourcesByActorType(final Class<? extends Actor> actorType,
                                                  final Set<ResourceKey> resources,
                                                  final BiConsumer<ResourceKey, TrackedResource> consumer) {
        final Map<ResourceKey, TrackedResource> tracked = trackedResourcesByActorType.get(actorType);
        if (tracked == null) {
            return;
        }
        // Tracked resources are never removed when a resource leaves the storage. Some repositories, like the one of
        // the External Storage, keep every resource a player ever moved through them, so this map can grow far
        // larger than the set of resources asked for. Walk whichever side is smaller, so that the cost is never
        // higher than looking up each requested resource one by one.
        if (resources.size() < tracked.size()) {
            for (final ResourceKey resource : resources) {
                final TrackedResource trackedResource = tracked.get(resource);
                if (trackedResource != null) {
                    consumer.accept(resource, trackedResource);
                }
            }
            return;
        }
        tracked.forEach((resource, trackedResource) -> {
            if (resources.contains(resource)) {
                consumer.accept(resource, trackedResource);
            }
        });
    }
}
