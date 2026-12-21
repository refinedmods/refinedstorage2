package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeId;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeTypeId;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorState;
import com.refinedmods.refinedstorage.api.network.node.NetworkNode;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetailsProvider;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeType;
import com.refinedmods.refinedstorage.api.network.node.StorageNetworkNodeDetailsProvider;
import com.refinedmods.refinedstorage.api.storage.composite.PriorityProvider;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.networking.NetworkMonitorDeviceCategory;
import com.refinedmods.refinedstorage.common.api.networking.NetworkMonitorDeviceType;
import com.refinedmods.refinedstorage.common.api.support.network.InWorldNetworkNodeContainer;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;
import static java.util.Objects.requireNonNull;

class NetworkMonitorDeviceMapper {
    private static final NetworkMonitorDeviceType UNKNOWN_DEVICE_TYPE = new NetworkMonitorDeviceType(
        createIdentifier("unknown"),
        createTranslation("gui", "network_monitor.unknown_device_type")
    );

    private final MonitorState state;

    NetworkMonitorDeviceMapper(final MonitorState state) {
        this.state = state;
    }

    List<NetworkMonitorDeviceGroup> getDeviceGroups() {
        return state.getTypes().stream().map(this::toDeviceGroup).toList();
    }

    private NetworkMonitorDeviceGroup toDeviceGroup(final NetworkNodeType nodeType) {
        final MonitorNodeTypeId typeId = requireNonNull(state.getTypeId(nodeType));
        final List<NetworkMonitorDevice> devices = state.getNodes(nodeType)
            .stream()
            .map(this::toDevice)
            .filter(Objects::nonNull)
            .toList();
        return new NetworkMonitorDeviceGroup(typeId.id(), getDeviceType(nodeType), devices);
    }

    @Nullable
    NetworkMonitorDevice getDevice(final MonitorNodeId id) {
        final NetworkNode node = state.getNode(id);
        if (node == null) {
            return null;
        }
        return toDevice(node);
    }

    @Nullable
    NetworkMonitorDeviceType getDeviceType(final MonitorNodeTypeId typeId) {
        final NetworkNodeType nodeType = state.getType(typeId);
        if (nodeType == null) {
            return null;
        }
        return getDeviceType(nodeType);
    }

    NetworkMonitorDeviceType getDeviceType(final NetworkNodeType nodeType) {
        return RefinedStorageApi.INSTANCE.getNetworkMonitorDeviceType(nodeType)
            .orElseGet(() -> createUnregisteredDeviceType(nodeType));
    }

    private NetworkMonitorDeviceType createUnregisteredDeviceType(final NetworkNodeType nodeType) {
        return state.getIds(nodeType)
            .stream()
            .map(state::getContainer)
            .filter(InWorldNetworkNodeContainer.class::isInstance)
            .map(InWorldNetworkNodeContainer.class::cast)
            .map(container -> container.getBlockState().getBlock())
            .findFirst()
            .map(block -> new NetworkMonitorDeviceType(BuiltInRegistries.BLOCK.getKey(block), block.getName()))
            .orElse(UNKNOWN_DEVICE_TYPE);
    }

    NetworkMonitorDeviceCategory getDeviceCategory(final NetworkNodeType nodeType) {
        return RefinedStorageApi.INSTANCE.getNetworkMonitorDeviceCategory(getDeviceType(nodeType));
    }

    @Nullable
    @SuppressWarnings("deprecation")
    private NetworkMonitorDevice toDevice(final NetworkNode node) {
        final MonitorNodeId id = requireNonNull(state.getId(node));
        if (!(state.getContainer(id) instanceof InWorldNetworkNodeContainer container)) {
            return null;
        }
        final Item item = container.getBlockState().getBlock().asItem();
        if (item == Items.AIR) {
            return null;
        }
        final PriorityProvider priorityProvider = node instanceof StorageNetworkNodeDetailsProvider storage
            ? storage.getPriority()
            : null;
        return new NetworkMonitorDevice(
            id.id(),
            container.getLevelName(),
            node instanceof NetworkNodeDetailsProvider provider ? provider.getEnergyUsage() : 0,
            priorityProvider != null ? OptionalInt.of(priorityProvider.getInsertPriority()) : OptionalInt.empty(),
            priorityProvider != null ? OptionalInt.of(priorityProvider.getExtractPriority()) : OptionalInt.empty(),
            item.builtInRegistryHolder()
        );
    }
}
