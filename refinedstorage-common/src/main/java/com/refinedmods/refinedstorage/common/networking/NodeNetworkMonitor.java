package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNetworkNode;

class NodeNetworkMonitor extends AbstractNetworkMonitor {
    private final MonitorNetworkNode node;

    NodeNetworkMonitor(final MonitorNetworkNode node) {
        super(node.getTracker());
        this.node = node;
    }

    @Override
    public boolean isActive() {
        return node.isActive();
    }
}
