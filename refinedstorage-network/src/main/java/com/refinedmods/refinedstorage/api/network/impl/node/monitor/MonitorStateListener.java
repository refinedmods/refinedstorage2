package com.refinedmods.refinedstorage.api.network.impl.node.monitor;

public interface MonitorStateListener {
    void onNodeTracked(MonitorNodeId id, MonitorNodeTypeId typeId);

    void onNodeUntracked(MonitorNodeId id);

    void onActiveChanged(boolean newActive);
}
