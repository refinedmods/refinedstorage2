package com.refinedmods.refinedstorage.common.api.storage;

import com.refinedmods.refinedstorage.api.storage.Storage;
import com.refinedmods.refinedstorage.api.storage.limited.LimitedStorage;

import org.apiguardian.api.API;
import org.jspecify.annotations.Nullable;

/**
 * Information about a storage.
 *
 * @param stored   the amount stored
 * @param capacity the capacity, or 0 if the storage has no capacity
 * @param type     the storage type, or {@code null} if it is not known
 */
@API(status = API.Status.STABLE, since = "2.0.0-milestone.1.2")
public record StorageInfo(long stored, long capacity, @Nullable StorageType type) {
    public static final StorageInfo UNKNOWN = new StorageInfo(0, 0);

    /**
     * Creates storage info without a known storage type.
     *
     * @param stored   the amount stored
     * @param capacity the capacity, or 0 if the storage has no capacity
     */
    public StorageInfo(final long stored, final long capacity) {
        this(stored, capacity, null);
    }

    public static StorageInfo of(final Storage storage) {
        return new StorageInfo(
            storage.getStored(),
            storage instanceof LimitedStorage limitedStorage ? limitedStorage.getCapacity() : 0L,
            storage instanceof SerializableStorage serializableStorage ? serializableStorage.getType() : null
        );
    }
}
