package com.refinedmods.refinedstorage.api.network.impl.node.relay;

import com.refinedmods.refinedstorage.api.resource.ResourceKey;

interface RelayOutputListener {
    void exposedResourceChanged(ResourceKey resource, long change, long totalStored);

    void exposedStorageReset();
}
