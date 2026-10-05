package com.refinedmods.refinedstorage.common.storage;

import com.refinedmods.refinedstorage.api.network.impl.node.MergedStorageContentsNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.MergedNetworkNodeDetails;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsBuilder;
import com.refinedmods.refinedstorage.common.api.networking.PlatformMergedNetworkNodeDetailsElement;
import com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsBuilderImpl;

public final class MergedStorageContentsElement implements PlatformMergedNetworkNodeDetailsElement<Boolean> {
    public static final MergedStorageContentsElement INSTANCE = new MergedStorageContentsElement();

    private MergedStorageContentsElement() {
    }

    public static void register(final MergedNetworkNodeDetails details) {
        details.getOrCreate(INSTANCE);
    }

    @Override
    public Boolean create() {
        return true;
    }

    @Override
    public void build(final Boolean state,
                      final MergedNetworkNodeDetails merged,
                      final NetworkNodeDetailsBuilder builder) {
        final MergedStorageContentsNetworkNodeDetails contents = merged.get(
            MergedStorageContentsNetworkNodeDetails.ELEMENT
        );
        if (contents != null && builder instanceof NetworkNodeDetailsBuilderImpl builderImpl) {
            builderImpl.storage(contents);
        }
    }
}
