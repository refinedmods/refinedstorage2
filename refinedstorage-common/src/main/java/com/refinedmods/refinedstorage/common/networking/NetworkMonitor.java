package com.refinedmods.refinedstorage.common.networking;

import java.util.List;

interface NetworkMonitor {
    boolean isActive();

    List<NetworkMonitorDeviceGroup> getDeviceGroups();

    NetworkMonitorNetworkStatistics getNetworkStatistics();

    NetworkMonitorSession open(NetworkMonitorSessionListener listener);

    void close(NetworkMonitorSession session);
}
