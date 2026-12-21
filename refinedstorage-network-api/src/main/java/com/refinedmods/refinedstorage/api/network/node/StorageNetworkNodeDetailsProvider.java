package com.refinedmods.refinedstorage.api.network.node;

import com.refinedmods.refinedstorage.api.storage.Storage;
import com.refinedmods.refinedstorage.api.storage.composite.PriorityProvider;

import java.util.function.Predicate;

import org.apiguardian.api.API;
import org.jspecify.annotations.Nullable;

@API(status = API.Status.STABLE, since = "3.3.0")
public interface StorageNetworkNodeDetailsProvider extends NetworkNodeDetailsProvider {
    /**
     * @return the priority of this storage, or {@code null} if it has none
     */
    @Nullable PriorityProvider getPriority();

    /**
     * @param storageFilter which storages to count
     * @return the capacity of the storages that match the filter
     */
    default long getCapacity(final Predicate<Storage> storageFilter) {
        return 0;
    }

    /**
     * @param storageFilter which storages to count
     * @return the stored amount of the storages that match the filter
     */
    default long getStored(final Predicate<Storage> storageFilter) {
        return 0;
    }
}
