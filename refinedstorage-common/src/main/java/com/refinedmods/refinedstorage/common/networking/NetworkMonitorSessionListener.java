package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeId;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeTypeId;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.common.api.networking.NetworkMonitorDeviceType;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;

import org.jspecify.annotations.Nullable;

public interface NetworkMonitorSessionListener {
    void onDeviceAdded(MonitorNodeTypeId groupId, NetworkMonitorDeviceType type, NetworkMonitorDevice device);

    void onDeviceRemoved(MonitorNodeId id);

    void onDeviceUpdated(MonitorNodeId id, long energyUsage, boolean active);

    void onActiveChanged(boolean active);

    void onDetailsChanged(@Nullable MonitorNodeId id, NetworkNodeDetails details);

    void onDetailsResourceChanged(PlatformResourceKey resource, long change, long stored, long capacity);

    void onDetailsEnergyChanged(long stored, long capacity);
}
