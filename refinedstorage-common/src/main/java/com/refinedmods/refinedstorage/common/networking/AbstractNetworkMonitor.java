package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorState;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.storage.SerializableStorage;
import com.refinedmods.refinedstorage.common.api.storage.StorageType;

import java.util.List;

abstract class AbstractNetworkMonitor implements NetworkMonitor {
    protected final MonitorState state;
    private final NetworkMonitorDeviceMapper deviceMapper;

    protected AbstractNetworkMonitor(final MonitorState state) {
        this.state = state;
        this.deviceMapper = new NetworkMonitorDeviceMapper(state);
    }

    @Override
    public List<NetworkMonitorDeviceGroup> getDeviceGroups() {
        return deviceMapper.getDeviceGroups();
    }

    @Override
    public NetworkMonitorNetworkStatistics getNetworkStatistics() {
        final int amountOfDevices = state.getNodeCount();
        final long energyUsage = state.getTotalEnergyUsage();
        final long energyStored = state.getEnergyStored();
        final long energyCapacity = state.getEnergyCapacity();
        return new NetworkMonitorNetworkStatistics(energyUsage, energyStored, energyCapacity, amountOfDevices,
            getStorageStatistics());
    }

    private List<NetworkMonitorNetworkStatistics.StorageStatistics> getStorageStatistics() {
        return RefinedStorageApi.INSTANCE.getStorageTypeRegistry().getAll().stream().map(this::createStorageStatistics)
            .toList();
    }

    private NetworkMonitorNetworkStatistics.StorageStatistics createStorageStatistics(final StorageType type) {
        return new NetworkMonitorNetworkStatistics.StorageStatistics(
            type,
            state.getStored(storage -> storage instanceof SerializableStorage s && s.getType() == type),
            state.getCapacity(storage -> storage instanceof SerializableStorage s && s.getType() == type)
        );
    }

    @Override
    public NetworkMonitorSession open(final NetworkMonitorSessionListener listener) {
        return NetworkMonitorSession.open(state, deviceMapper, listener, this::onSessionClosed);
    }

    protected void onSessionClosed() {
        // no op
    }
}
