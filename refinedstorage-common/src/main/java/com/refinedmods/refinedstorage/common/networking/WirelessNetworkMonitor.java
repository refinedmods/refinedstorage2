package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.energy.EnergyNetworkComponent;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorState;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.support.network.item.NetworkItemContext;
import com.refinedmods.refinedstorage.common.api.support.slotreference.PlayerSlotReference;

import java.util.List;

import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

class WirelessNetworkMonitor implements NetworkMonitor {
    private final MonitorState state = new MonitorState();
    private final NetworkMonitorDeviceMapper deviceMapper = new NetworkMonitorDeviceMapper(state);
    private final NetworkItemContext context;
    private final PlayerSlotReference playerSlotReference;
    @Nullable
    private final Network network;

    WirelessNetworkMonitor(@Nullable final Network network,
                           final NetworkItemContext context,
                           final PlayerSlotReference playerSlotReference) {
        this.network = network;
        this.context = context;
        this.playerSlotReference = playerSlotReference;
        this.state.setNetwork(network);
    }

    @Override
    public NetworkMonitorStatus getStatus() {
        if (!context.isBound()) {
            return NetworkMonitorStatus.UNBOUND;
        }
        if (!context.isActive()) {
            return NetworkMonitorStatus.OUT_OF_ENERGY;
        }
        if (network == null) {
            return context.isOutOfRange()
                ? NetworkMonitorStatus.NETWORK_OUT_OF_RANGE
                : NetworkMonitorStatus.NETWORK_UNREACHABLE;
        }
        return getNetworkStatus(network);
    }

    private static NetworkMonitorStatus getNetworkStatus(final Network network) {
        if (!RefinedStorageApi.INSTANCE.isEnergyRequired()) {
            return NetworkMonitorStatus.ACTIVE;
        }
        final long stored = network.getComponent(EnergyNetworkComponent.class).getStored();
        return stored > 0 ? NetworkMonitorStatus.ACTIVE : NetworkMonitorStatus.NETWORK_OUT_OF_ENERGY;
    }

    @Override
    @Nullable
    public Network getNetwork() {
        return network;
    }

    @Override
    public List<NetworkMonitorDeviceGroup> getDeviceGroups() {
        return deviceMapper.getDeviceGroups();
    }

    @Override
    public NetworkMonitorNetworkStatistics getNetworkStatistics() {
        return NetworkMonitorNetworkStatistics.of(state);
    }

    @Override
    public boolean canMenuStayOpen(final Player player) {
        return playerSlotReference.get(player).getItem() instanceof WirelessNetworkMonitorItem;
    }

    @Override
    public NetworkMonitorSession open(final NetworkMonitorSessionListener listener) {
        return NetworkMonitorSession.open(state, deviceMapper, listener);
    }

    @Override
    public void close(final NetworkMonitorSession session) {
        session.close();
        state.setNetwork(null);
    }
}
