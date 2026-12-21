package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorListener;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeId;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeTypeId;
import com.refinedmods.refinedstorage.api.network.node.MergedBaseNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.MergedNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.MergedNetworkNodeDetailsElement;
import com.refinedmods.refinedstorage.api.network.node.NetworkNode;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetailsProvider;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeListener;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeType;
import com.refinedmods.refinedstorage.api.network.node.StorageNetworkNodeDetailsProvider;
import com.refinedmods.refinedstorage.api.storage.composite.PriorityProvider;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.networking.NetworkMonitorDeviceCategory;
import com.refinedmods.refinedstorage.common.api.networking.NetworkMonitorDeviceType;
import com.refinedmods.refinedstorage.common.api.networking.PlatformMergedNetworkNodeDetailsElement;
import com.refinedmods.refinedstorage.common.api.storage.SerializableStorage;
import com.refinedmods.refinedstorage.common.api.support.network.InWorldNetworkNodeContainer;
import com.refinedmods.refinedstorage.common.content.BlockEntities;
import com.refinedmods.refinedstorage.common.content.ContentNames;
import com.refinedmods.refinedstorage.common.support.containermenu.NetworkNodeExtendedMenuProvider;
import com.refinedmods.refinedstorage.common.support.network.AbstractBaseNetworkNodeContainerBlockEntity;
import com.refinedmods.refinedstorage.common.support.network.PlatformNetworkNodeTypes;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamEncoder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;
import static java.util.Objects.requireNonNull;

public class NetworkMonitorBlockEntity extends AbstractBaseNetworkNodeContainerBlockEntity<MonitorNetworkNode>
    implements NetworkNodeExtendedMenuProvider<NetworkMonitorData> {
    private static final NetworkMonitorDeviceType UNKNOWN_DEVICE_TYPE = new NetworkMonitorDeviceType(
        createIdentifier("unknown"),
        createTranslation("gui", "network_monitor.unknown_device_type")
    );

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
    }

    @Override
    public Component getName() {
        return overrideName(ContentNames.NETWORK_MONITOR);
    }

    @Override
    public NetworkMonitorData getMenuData() {
        return new NetworkMonitorData(mainNetworkNode.isActive(), getNetworkStatistics(),
            mainNetworkNode.getTypes().stream().map(this::toDeviceGroup).toList());
    }

    public NetworkMonitorNetworkStatistics getNetworkStatistics() {
        final int amountOfDevices = mainNetworkNode.getNodeCount();
        final long energyUsage = mainNetworkNode.getTotalEnergyUsage();
        final long energyStored = mainNetworkNode.getEnergyStored();
        final long energyCapacity = mainNetworkNode.getEnergyCapacity();
        final List<NetworkMonitorNetworkStatistics.StorageStatistics> storageStatistics =
            RefinedStorageApi.INSTANCE.getStorageTypeRegistry().getAll()
                .stream()
                .map(type -> new NetworkMonitorNetworkStatistics.StorageStatistics(
                    type,
                    mainNetworkNode.getStored(storage -> storage instanceof SerializableStorage serializable
                        && serializable.getType() == type),
                    mainNetworkNode.getCapacity(storage -> storage instanceof SerializableStorage serializable
                        && serializable.getType() == type)
                ))
                .toList();
        return new NetworkMonitorNetworkStatistics(energyUsage, energyStored, energyCapacity, amountOfDevices,
            storageStatistics);
    }

    private NetworkMonitorDeviceGroup toDeviceGroup(final NetworkNodeType nodeType) {
        final NetworkMonitorDeviceType deviceType = getDeviceType(nodeType);
        final List<NetworkMonitorDevice> devices = toDevices(nodeType);
        final MonitorNodeTypeId typeId = requireNonNull(mainNetworkNode.getTypeId(nodeType));
        return new NetworkMonitorDeviceGroup(typeId.id(), deviceType, devices);
    }

    private List<NetworkMonitorDevice> toDevices(final NetworkNodeType nodeType) {
        return mainNetworkNode.getNodes(nodeType).stream().map(this::toDevice).filter(Objects::nonNull).toList();
    }

    @Nullable
    public NetworkMonitorDevice getDevice(final MonitorNodeId id) {
        final NetworkNode node = mainNetworkNode.getNode(id);
        if (node == null) {
            return null;
        }
        return toDevice(node);
    }

    @Nullable
    public NetworkMonitorDeviceType getDeviceType(final MonitorNodeTypeId typeId) {
        final NetworkNodeType nodeType = mainNetworkNode.getType(typeId);
        if (nodeType == null) {
            return null;
        }
        return getDeviceType(nodeType);
    }

    private NetworkMonitorDeviceType getDeviceType(final NetworkNodeType nodeType) {
        return RefinedStorageApi.INSTANCE.getNetworkMonitorDeviceType(nodeType)
            .orElseGet(() -> createUnregisteredDeviceType(nodeType));
    }

    private NetworkMonitorDeviceType createUnregisteredDeviceType(final NetworkNodeType nodeType) {
        return mainNetworkNode.getIds(nodeType)
            .stream()
            .map(mainNetworkNode::getContainer)
            .filter(InWorldNetworkNodeContainer.class::isInstance)
            .map(InWorldNetworkNodeContainer.class::cast)
            .map(container -> container.getBlockState().getBlock())
            .findFirst()
            .map(block -> new NetworkMonitorDeviceType(BuiltInRegistries.BLOCK.getKey(block), block.getName()))
            .orElse(UNKNOWN_DEVICE_TYPE);
    }

    @Nullable
    NetworkMonitorDeviceCategory getDeviceCategory(final MonitorNodeTypeId typeId) {
        final NetworkMonitorDeviceType deviceType = getDeviceType(typeId);
        if (deviceType == null) {
            return null;
        }
        return RefinedStorageApi.INSTANCE.getNetworkMonitorDeviceCategory(deviceType);
    }

    Set<MonitorNodeId> getDeviceIds(final NetworkMonitorDeviceCategory category) {
        return mainNetworkNode.getTypes()
            .stream()
            .filter(nodeType -> RefinedStorageApi.INSTANCE.getNetworkMonitorDeviceCategory(getDeviceType(nodeType))
                == category)
            .flatMap(nodeType -> mainNetworkNode.getIds(nodeType).stream())
            .collect(Collectors.toSet());
    }

    Set<MonitorNodeId> getDeviceIds(final MonitorNodeTypeId typeId) {
        final NetworkNodeType nodeType = mainNetworkNode.getType(typeId);
        if (nodeType == null) {
            return Set.of();
        }
        return mainNetworkNode.getIds(nodeType);
    }

    @Nullable
    @SuppressWarnings("deprecation")
    private NetworkMonitorDevice toDevice(final NetworkNode node) {
        final MonitorNodeId id = requireNonNull(mainNetworkNode.getId(node));
        if (!(mainNetworkNode.getContainer(id) instanceof InWorldNetworkNodeContainer container)) {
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
            node instanceof NetworkNodeDetailsProvider prov ? prov.getEnergyUsage() : 0,
            priorityProvider != null ? OptionalInt.of(priorityProvider.getInsertPriority()) : OptionalInt.empty(),
            priorityProvider != null ? OptionalInt.of(priorityProvider.getExtractPriority()) : OptionalInt.empty(),
            item.builtInRegistryHolder()
        );
    }

    @Override
    public StreamEncoder<RegistryFriendlyByteBuf, NetworkMonitorData> getMenuCodec() {
        return NetworkMonitorData.STREAM_CODEC;
    }

    @Override
    public AbstractContainerMenu createMenu(final int syncId, final Inventory inventory, final Player player) {
        return new NetworkMonitorContainerMenu(syncId, inventory, this);
    }

    void addListener(final MonitorListener monitorListener) {
        mainNetworkNode.addListener(monitorListener);
    }

    void addNodeListener(final MonitorNodeId nodeId, final NetworkNodeListener listener) {
        mainNetworkNode.addNodeListener(nodeId, listener);
    }

    @Nullable
    NetworkNodeDetails createDetails(final MonitorNodeId nodeId) {
        return mainNetworkNode.createDetails(nodeId);
    }

    NetworkNodeDetails createDetails(final Collection<MonitorNodeId> nodeIds) {
        final MergedNetworkNodeDetails merged = mainNetworkNode.mergeDetails(nodeIds);
        final NetworkNodeDetails details = MergedBaseNetworkNodeDetails.toDetails(merged);
        final NetworkNodeDetailsBuilderImpl builder = new NetworkNodeDetailsBuilderImpl();
        for (final MergedNetworkNodeDetailsElement<?> element : merged.getElements()) {
            if (element instanceof PlatformMergedNetworkNodeDetailsElement<?> platformElement) {
                build(platformElement, merged, builder);
            }
        }
        return builder.getElements().isEmpty() ? details : builder.build(details);
    }

    private static <T> void build(final PlatformMergedNetworkNodeDetailsElement<T> element,
                                  final MergedNetworkNodeDetails merged,
                                  final NetworkNodeDetailsBuilderImpl builder) {
        final T state = merged.get(element);
        if (state != null) {
            element.build(state, merged, builder);
        }
    }

    void removeListener(final MonitorListener monitorListener) {
        mainNetworkNode.removeListener(monitorListener);
    }

    void removeNodeListener(final MonitorNodeId nodeId, final NetworkNodeListener listener) {
        mainNetworkNode.removeNodeListener(nodeId, listener);
    }
}
