package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.energy.EnergyNetworkComponent;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorListener;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorTracker;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.support.network.item.NetworkItemContext;

import org.jspecify.annotations.Nullable;

class WirelessNetworkMonitor extends AbstractNetworkMonitor {
    private final NetworkItemContext context;
    @Nullable
    private final Network network;

    WirelessNetworkMonitor(@Nullable final Network network, final NetworkItemContext context) {
        super(new MonitorTracker());
        this.network = network;
        this.context = context;
        this.tracker.setNetwork(network);
    }

    @Override
    public boolean isActive() {
        final boolean networkActive = network != null && (!RefinedStorageApi.INSTANCE.isEnergyRequired()
            || network.getComponent(EnergyNetworkComponent.class).getStored() > 0);
        return networkActive && context.isActive();
    }

    @Override
    public void removeListener(final MonitorListener monitorListener) {
        super.removeListener(monitorListener);
        tracker.setNetwork(null);
    }
}
