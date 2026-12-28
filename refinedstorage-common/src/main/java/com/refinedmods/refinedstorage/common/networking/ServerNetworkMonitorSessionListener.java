package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeId;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeTypeId;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.common.api.networking.NetworkMonitorDeviceType;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;
import com.refinedmods.refinedstorage.common.support.packet.s2c.S2CPackets;

import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

class ServerNetworkMonitorSessionListener implements NetworkMonitorSessionListener {
    private final ServerPlayer player;
    private final Runnable activeChangedListener;

    ServerNetworkMonitorSessionListener(final ServerPlayer player, final Runnable activeChangedListener) {
        this.player = player;
        this.activeChangedListener = activeChangedListener;
    }

    @Override
    public void onDeviceAdded(final MonitorNodeTypeId groupId,
                              final NetworkMonitorDeviceType type,
                              final NetworkMonitorDevice device) {
        S2CPackets.sendNetworkMonitorDeviceAdded(player, groupId, type, device);
    }

    @Override
    public void onDeviceRemoved(final MonitorNodeId id) {
        S2CPackets.sendNetworkMonitorDeviceRemoved(player, id);
    }

    @Override
    public void onDeviceUpdated(final MonitorNodeId id, final long energyUsage, final boolean active) {
        S2CPackets.sendNetworkMonitorDeviceUpdated(player, id, energyUsage, active);
    }

    @Override
    public void onActiveChanged(final boolean active) {
        activeChangedListener.run();
    }

    @Override
    public void onDetailsChanged(@Nullable final MonitorNodeId id, final NetworkNodeDetails details) {
        S2CPackets.sendNetworkMonitorDetailsUpdate(player, id, details);
    }

    @Override
    public void onDetailsResourceChanged(final PlatformResourceKey resource,
                                         final long change,
                                         final long stored,
                                         final long capacity) {
        S2CPackets.sendNetworkMonitorDetailsResourceUpdate(player, resource, change, stored, capacity);
    }

    @Override
    public void onDetailsEnergyChanged(final long stored, final long capacity) {
        S2CPackets.sendNetworkMonitorDetailsEnergyUpdate(player, stored, capacity);
    }
}
