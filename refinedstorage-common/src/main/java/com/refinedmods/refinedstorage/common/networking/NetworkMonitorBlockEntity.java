package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.energy.EnergyNetworkComponent;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNetworkNode;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.content.BlockEntities;
import com.refinedmods.refinedstorage.common.content.ContentNames;
import com.refinedmods.refinedstorage.common.support.containermenu.NetworkNodeExtendedMenuProvider;
import com.refinedmods.refinedstorage.common.support.network.AbstractBaseNetworkNodeContainerBlockEntity;
import com.refinedmods.refinedstorage.common.support.network.PlatformNetworkNodeTypes;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamEncoder;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public class NetworkMonitorBlockEntity extends AbstractBaseNetworkNodeContainerBlockEntity<MonitorNetworkNode>
    implements NetworkNodeExtendedMenuProvider<NetworkMonitorData>, NetworkMonitor {
    private final NetworkMonitorDeviceMapper deviceMapper;

    public NetworkMonitorBlockEntity(final BlockPos pos, final BlockState state) {
        super(
            BlockEntities.INSTANCE.getNetworkMonitor(),
            pos,
            state,
            new MonitorNetworkNode(
                PlatformNetworkNodeTypes.NETWORK_MONITOR,
                Platform.INSTANCE.getConfig().getNetworkMonitor().getEnergyUsage()
            )
        );
        this.deviceMapper = new NetworkMonitorDeviceMapper(mainNetworkNode.getState());
    }

    @Override
    public Component getName() {
        return overrideName(ContentNames.NETWORK_MONITOR);
    }

    @Override
    public NetworkMonitorData getMenuData() {
        return new NetworkMonitorData(getStatus(), getNetworkStatistics(), getDeviceGroups());
    }

    @Override
    public StreamEncoder<RegistryFriendlyByteBuf, NetworkMonitorData> getMenuCodec() {
        return NetworkMonitorData.STREAM_CODEC;
    }

    @Override
    public AbstractContainerMenu createMenu(final int syncId, final Inventory inventory, final Player player) {
        return new NetworkMonitorContainerMenu(syncId, player, this);
    }

    @Override
    public NetworkMonitorStatus getStatus() {
        if (mainNetworkNode.isActive()) {
            return NetworkMonitorStatus.ACTIVE;
        }
        final Network network = mainNetworkNode.getNetwork();
        if (network != null && isOutOfEnergy(network)) {
            return NetworkMonitorStatus.NETWORK_OUT_OF_ENERGY;
        }
        return NetworkMonitorStatus.INACTIVE;
    }

    private boolean isOutOfEnergy(final Network network) {
        return RefinedStorageApi.INSTANCE.isEnergyRequired()
            && network.getComponent(EnergyNetworkComponent.class).getStored() < mainNetworkNode.getEnergyUsage();
    }

    @Override
    @Nullable
    public Network getNetwork() {
        return mainNetworkNode.getNetwork();
    }

    @Override
    public List<NetworkMonitorDeviceGroup> getDeviceGroups() {
        return deviceMapper.getDeviceGroups();
    }

    @Override
    public NetworkMonitorNetworkStatistics getNetworkStatistics() {
        return NetworkMonitorNetworkStatistics.of(mainNetworkNode.getState());
    }

    @Override
    public boolean canMenuStayOpen(final Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public NetworkMonitorSession open(final NetworkMonitorSessionListener listener) {
        return NetworkMonitorSession.open(mainNetworkNode.getState(), deviceMapper, listener);
    }

    @Override
    public void close(final NetworkMonitorSession session) {
        session.close();
    }
}
