package com.refinedmods.refinedstorage.common.api.networking;

import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;

import com.mojang.serialization.Codec;
import org.apiguardian.api.API;

/**
 * Register it with {@link RefinedStorageApi#getCableAttachmentTypeRegistry()}.
 *
 * @param <T> the type of the data that is stored
 */
@API(status = API.Status.STABLE, since = "3.6.0")
public interface CableAttachmentType<T> {
    Codec<T> getCodec();

    /**
     * Called while the block entity is still being constructed, so only store the context here.
     *
     * @param context the context of the attachment
     * @return the attachment
     */
    CableAttachment<T> create(CableAttachmentContext context);
}
