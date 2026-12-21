package com.refinedmods.refinedstorage.api.network.impl.node;

import com.refinedmods.refinedstorage.api.network.node.NetworkNodeType;

public class ConfigurableEnergyNetworkNode extends AbstractDetailsProviderNetworkNode {
    private long energyUsage;

    public ConfigurableEnergyNetworkNode(final NetworkNodeType type, final long energyUsage) {
        super(type);
        this.energyUsage = energyUsage;
    }

    public void setEnergyUsage(final long energyUsage) {
        this.energyUsage = energyUsage;
        notifyDetailsChanged();
    }

    @Override
    public long getEnergyUsage() {
        return energyUsage;
    }
}
