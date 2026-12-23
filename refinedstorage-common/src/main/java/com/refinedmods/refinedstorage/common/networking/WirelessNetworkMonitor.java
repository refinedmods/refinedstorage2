package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.energy.EnergyNetworkComponent;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorState;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.support.network.item.NetworkItemContext;

import java.util.List;

import org.jspecify.annotations.Nullable;

class WirelessNetworkMonitor implements NetworkMonitor {
    private final MonitorState state = new MonitorState();
    private final NetworkMonitorDeviceMapper deviceMapper = new NetworkMonitorDeviceMapper(state);
    private final NetworkItemContext context;
    @Nullable
    private final Network network;

    WirelessNetworkMonitor(@Nullable final Network network, final NetworkItemContext context) {
        this.network = network;
        this.context = context;
        this.state.setNetwork(network);
    }

    @Override
    public boolean isActive() {
        final boolean networkActive = network != null && (!RefinedStorageApi.INSTANCE.isEnergyRequired()
            || network.getComponent(EnergyNetworkComponent.class).getStored() > 0);
        return networkActive && context.isActive();
    }

    @Override
    @Nullable
    public Network getNetwork() {
        return network;
    }

    @Override
    public List<NetworkMonitorDeviceGroup> getDeviceGroups() {
        return deviceMapper.getDeviceGroups();
    }

    @Override
    public NetworkMonitorNetworkStatistics getNetworkStatistics() {
        return NetworkMonitorNetworkStatistics.of(state);
    }

    @Override
    public NetworkMonitorSession open(final NetworkMonitorSessionListener listener) {
        return NetworkMonitorSession.open(state, deviceMapper, listener);
    }

    @Override
    public void close(final NetworkMonitorSession session) {
        session.close();
        state.setNetwork(null);
    }
}
