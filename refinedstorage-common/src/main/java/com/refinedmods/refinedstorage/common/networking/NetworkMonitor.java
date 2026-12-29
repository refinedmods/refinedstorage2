package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.Network;

import java.util.List;

import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

interface NetworkMonitor {
    NetworkMonitorStatus getStatus();

    @Nullable
    Network getNetwork();

    List<NetworkMonitorDeviceGroup> getDeviceGroups();

    NetworkMonitorNetworkStatistics getNetworkStatistics();

    NetworkMonitorSession open(NetworkMonitorSessionListener listener);

    void close(NetworkMonitorSession session);

    boolean canMenuStayOpen(Player player);
}
