package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorListener;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeId;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeTypeId;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeListener;
import com.refinedmods.refinedstorage.common.api.networking.NetworkMonitorDeviceCategory;
import com.refinedmods.refinedstorage.common.api.networking.NetworkMonitorDeviceType;

import java.util.Collection;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

interface NetworkMonitor {
    boolean isActive();

    List<NetworkMonitorDeviceGroup> getDeviceGroups();

    NetworkMonitorNetworkStatistics getNetworkStatistics();

    @Nullable
    NetworkMonitorDevice getDevice(MonitorNodeId id);

    @Nullable
    NetworkMonitorDeviceType getDeviceType(MonitorNodeTypeId typeId);

    @Nullable
    NetworkMonitorDeviceCategory getDeviceCategory(MonitorNodeTypeId typeId);

    Set<MonitorNodeId> getDeviceIds(NetworkMonitorDeviceCategory category);

    Set<MonitorNodeId> getDeviceIds(MonitorNodeTypeId typeId);

    void addListener(MonitorListener listener);

    void removeListener(MonitorListener listener);

    void addNodeListener(MonitorNodeId nodeId, NetworkNodeListener listener);

    void removeNodeListener(MonitorNodeId nodeId, NetworkNodeListener listener);

    @Nullable
    NetworkNodeDetails createDetails(MonitorNodeId nodeId);

    NetworkNodeDetails createDetails(Collection<MonitorNodeId> nodeIds);
}
