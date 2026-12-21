package com.refinedmods.refinedstorage.network.test.nodefactory;

import com.refinedmods.refinedstorage.api.network.impl.node.AbstractNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.externalstorage.ExternalStorageNetworkNode;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeType;
import com.refinedmods.refinedstorage.api.storage.tracked.InMemoryTrackedStorageRepository;

import java.util.Map;

public class ExternalStorageNetworkNodeFactory extends AbstractNetworkNodeFactory {
    public static final NetworkNodeType TYPE = new NetworkNodeType() {
    };

    @Override
    protected AbstractNetworkNode innerCreate(final Map<String, Object> properties) {
        final ExternalStorageNetworkNode externalStorage = new ExternalStorageNetworkNode(
            TYPE,
            getEnergyUsage(properties),
            () -> 0L
        );
        externalStorage.setTrackingRepository(new InMemoryTrackedStorageRepository());
        return externalStorage;
    }
}
