package com.refinedmods.refinedstorage.api.network.node.exporter;

import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;

import org.apiguardian.api.API;

/**
 * The destination of an exporter: what it accepts and how much the exporter should transfer or autocraft for it.
 */
@API(status = API.Status.STABLE, since = "2.0.0-milestone.2.4")
public interface ExporterTransferStrategy {
    /**
     * Inserts a resource into the destination.
     *
     * @param resource the resource
     * @param amount   the amount to insert
     * @param action   whether to simulate or execute the insertion
     * @param actor    the actor
     * @return the amount inserted
     */
    @API(status = API.Status.STABLE, since = "3.7.0")
    long insert(ResourceKey resource, long amount, Action action, Actor actor);

    /**
     * @param resource the resource
     * @return the amount the exporter should transfer at once, or 0 to skip the resource
     */
    @API(status = API.Status.STABLE, since = "3.7.0")
    long getTransferQuota(ResourceKey resource);

    /**
     * Only used when the exporter has autocrafting enabled.
     *
     * @param resource the resource
     * @return the amount to autocraft when the resource is missing, the transfer quota by default
     */
    @API(status = API.Status.STABLE, since = "3.7.0")
    default long getAutocraftingAmount(final ResourceKey resource) {
        return getTransferQuota(resource);
    }
}
