package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.common.content.Menus;

import net.minecraft.world.entity.player.Player;

public class WirelessNetworkMonitorContainerMenu extends NetworkMonitorContainerMenu {
    public WirelessNetworkMonitorContainerMenu(final int syncId, final NetworkMonitorData data) {
        super(Menus.INSTANCE.getWirelessNetworkMonitor(), syncId, data);
    }

    WirelessNetworkMonitorContainerMenu(final int syncId,
                                        final Player player,
                                        final NetworkMonitor networkMonitor) {
        super(Menus.INSTANCE.getWirelessNetworkMonitor(), syncId, player, networkMonitor, p -> true);
    }
}
