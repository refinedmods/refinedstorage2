package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.common.support.containermenu.ExtendedMenuProvider;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamEncoder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

class WirelessNetworkMonitorExtendedMenuProvider implements ExtendedMenuProvider<NetworkMonitorData> {
    private final Component name;
    private final NetworkMonitor networkMonitor;

    WirelessNetworkMonitorExtendedMenuProvider(final Component name, final NetworkMonitor networkMonitor) {
        this.name = name;
        this.networkMonitor = networkMonitor;
    }

    @Override
    public NetworkMonitorData getMenuData() {
        return new NetworkMonitorData(
            networkMonitor.getStatus(),
            networkMonitor.getNetworkStatistics(),
            networkMonitor.getDeviceGroups()
        );
    }

    @Override
    public StreamEncoder<RegistryFriendlyByteBuf, NetworkMonitorData> getMenuCodec() {
        return NetworkMonitorData.STREAM_CODEC;
    }

    @Override
    public Component getDisplayName() {
        return name;
    }

    @Override
    public AbstractContainerMenu createMenu(final int syncId, final Inventory inventory, final Player player) {
        return new WirelessNetworkMonitorContainerMenu(syncId, player, networkMonitor);
    }
}
