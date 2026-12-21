package com.refinedmods.refinedstorage.api.network.impl.node;

import com.refinedmods.refinedstorage.api.network.node.MergedNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;

public class BaseNetworkNodeDetails extends AbstractNetworkNodeDetails {
    public BaseNetworkNodeDetails(final long energyUsage, final boolean active) {
        super(energyUsage, active);
    }

    public static NetworkNodeDetails of(final AbstractNetworkNode node) {
        return new BaseNetworkNodeDetails(node.getEnergyUsage(), node.isActive());
    }

    public static NetworkNodeDetails of(final MergedNetworkNodeDetails merged) {
        final MergedBaseNetworkNodeDetails base = merged.getOrCreate(MergedBaseNetworkNodeDetails.ELEMENT);
        return new BaseNetworkNodeDetails(base.getEnergyUsage(), base.isActive());
    }
}
