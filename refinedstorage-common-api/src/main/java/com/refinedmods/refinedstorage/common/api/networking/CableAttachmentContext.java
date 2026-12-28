package com.refinedmods.refinedstorage.common.api.networking;

import net.minecraft.world.level.block.entity.BlockEntity;
import org.apiguardian.api.API;

/**
 * What a {@link CableAttachment} is attached to.
 */
@API(status = API.Status.STABLE, since = "3.6.0")
public interface CableAttachmentContext {
    BlockEntity getBlockEntity();

    /**
     * Call this on the server after the attachment changes, to save it and to send it to the client.
     * This also updates the neighbors and the whole network, so don't call it every tick.
     */
    void markChanged();
}
