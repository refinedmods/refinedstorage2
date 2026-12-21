package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeId;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeTypeId;
import com.refinedmods.refinedstorage.common.api.networking.NetworkMonitorDeviceCategory;

import org.jspecify.annotations.Nullable;

sealed interface NetworkMonitorSelector {
    @Nullable
    static NetworkMonitorSelector of(@Nullable final MonitorNodeId deviceId,
                                     @Nullable final MonitorNodeTypeId deviceGroupId,
                                     @Nullable final NetworkMonitorDeviceCategory deviceCategory) {
        if (deviceId != null) {
            return new Device(deviceId);
        }
        if (deviceGroupId != null) {
            return new Group(deviceGroupId);
        }
        if (deviceCategory != null) {
            return new Category(deviceCategory);
        }
        return null;
    }

    record Device(MonitorNodeId id) implements NetworkMonitorSelector {
    }

    record Group(MonitorNodeTypeId typeId) implements NetworkMonitorSelector {
    }

    record Category(NetworkMonitorDeviceCategory category) implements NetworkMonitorSelector {
    }
}
