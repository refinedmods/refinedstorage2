package com.refinedmods.refinedstorage.api.network.impl.node;

import com.refinedmods.refinedstorage.api.network.node.MergedNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;

public class SimpleNetworkNodeDetails extends AbstractNetworkNodeDetails {
    public SimpleNetworkNodeDetails(final long energyUsage, final boolean active) {
        super(energyUsage, active);
    }

    public static NetworkNodeDetails of(final AbstractNetworkNode node) {
        return new SimpleNetworkNodeDetails(node.getEnergyUsage(), node.isActive());
    }

    public static NetworkNodeDetails of(final MergedNetworkNodeDetails merged) {
        final MergedBaseNetworkNodeDetails base = merged.getOrCreate(MergedBaseNetworkNodeDetails.ELEMENT);
        return new SimpleNetworkNodeDetails(base.getEnergyUsage(), base.isActive());
    }
}
