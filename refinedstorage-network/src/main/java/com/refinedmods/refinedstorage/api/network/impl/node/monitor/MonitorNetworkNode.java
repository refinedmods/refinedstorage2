package com.refinedmods.refinedstorage.api.network.impl.node.monitor;

import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.impl.node.ConfigurableEnergyNetworkNode;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeType;

import org.jspecify.annotations.Nullable;

public class MonitorNetworkNode extends ConfigurableEnergyNetworkNode {
    private final MonitorTracker tracker = new MonitorTracker();

    public MonitorNetworkNode(final NetworkNodeType type, final long energyUsage) {
        super(type, energyUsage);
    }

    @Override
    public void setNetwork(@Nullable final Network newNetwork) {
        tracker.setNetwork(newNetwork);
        super.setNetwork(newNetwork);
    }

    @Override
    protected void onActiveChanged(final boolean newActive) {
        super.onActiveChanged(newActive);
        tracker.activeChanged(newActive);
    }

    public MonitorTracker getTracker() {
        return tracker;
    }
}
