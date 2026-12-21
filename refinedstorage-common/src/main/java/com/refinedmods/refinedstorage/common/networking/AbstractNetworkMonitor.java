package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorListener;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeId;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeTypeId;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorTracker;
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
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.networking.NetworkMonitorDeviceCategory;
import com.refinedmods.refinedstorage.common.api.networking.NetworkMonitorDeviceType;
import com.refinedmods.refinedstorage.common.api.networking.PlatformMergedNetworkNodeDetailsElement;
import com.refinedmods.refinedstorage.common.api.storage.SerializableStorage;
import com.refinedmods.refinedstorage.common.api.support.network.InWorldNetworkNodeContainer;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;
import static java.util.Objects.requireNonNull;

abstract class AbstractNetworkMonitor implements NetworkMonitor {
    private static final NetworkMonitorDeviceType UNKNOWN_DEVICE_TYPE = new NetworkMonitorDeviceType(
        createIdentifier("unknown"),
        createTranslation("gui", "network_monitor.unknown_device_type")
    );

    protected final MonitorTracker tracker;

    protected AbstractNetworkMonitor(final MonitorTracker tracker) {
        this.tracker = tracker;
    }

    @Override
    public List<NetworkMonitorDeviceGroup> getDeviceGroups() {
        return tracker.getTypes().stream().map(this::toDeviceGroup).toList();
    }

    @Override
    public NetworkMonitorNetworkStatistics getNetworkStatistics() {
        final int amountOfDevices = tracker.getNodeCount();
        final long energyUsage = tracker.getTotalEnergyUsage();
        final long energyStored = tracker.getEnergyStored();
        final long energyCapacity = tracker.getEnergyCapacity();
        final List<NetworkMonitorNetworkStatistics.StorageStatistics> storageStatistics =
            RefinedStorageApi.INSTANCE.getStorageTypeRegistry().getAll()
                .stream()
                .map(type -> new NetworkMonitorNetworkStatistics.StorageStatistics(
                    type,
                    tracker.getStored(storage -> storage instanceof SerializableStorage serializable
                        && serializable.getType() == type),
                    tracker.getCapacity(storage -> storage instanceof SerializableStorage serializable
                        && serializable.getType() == type)
                ))
                .toList();
        return new NetworkMonitorNetworkStatistics(energyUsage, energyStored, energyCapacity, amountOfDevices,
            storageStatistics);
    }

    private NetworkMonitorDeviceGroup toDeviceGroup(final NetworkNodeType nodeType) {
        final NetworkMonitorDeviceType deviceType = getDeviceType(nodeType);
        final List<NetworkMonitorDevice> devices = toDevices(nodeType);
        final MonitorNodeTypeId typeId = requireNonNull(tracker.getTypeId(nodeType));
        return new NetworkMonitorDeviceGroup(typeId.id(), deviceType, devices);
    }

    private List<NetworkMonitorDevice> toDevices(final NetworkNodeType nodeType) {
        return tracker.getNodes(nodeType).stream().map(this::toDevice).filter(Objects::nonNull).toList();
    }

    @Nullable
    @Override
    public NetworkMonitorDevice getDevice(final MonitorNodeId id) {
        final NetworkNode node = tracker.getNode(id);
        if (node == null) {
            return null;
        }
        return toDevice(node);
    }

    @Nullable
    @Override
    public NetworkMonitorDeviceType getDeviceType(final MonitorNodeTypeId typeId) {
        final NetworkNodeType nodeType = tracker.getType(typeId);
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
        return tracker.getIds(nodeType)
            .stream()
            .map(tracker::getContainer)
            .filter(InWorldNetworkNodeContainer.class::isInstance)
            .map(InWorldNetworkNodeContainer.class::cast)
            .map(container -> container.getBlockState().getBlock())
            .findFirst()
            .map(block -> new NetworkMonitorDeviceType(BuiltInRegistries.BLOCK.getKey(block), block.getName()))
            .orElse(UNKNOWN_DEVICE_TYPE);
    }

    @Nullable
    @Override
    public NetworkMonitorDeviceCategory getDeviceCategory(final MonitorNodeTypeId typeId) {
        final NetworkMonitorDeviceType deviceType = getDeviceType(typeId);
        if (deviceType == null) {
            return null;
        }
        return RefinedStorageApi.INSTANCE.getNetworkMonitorDeviceCategory(deviceType);
    }

    @Override
    public Set<MonitorNodeId> getDeviceIds(final NetworkMonitorDeviceCategory category) {
        return tracker.getTypes()
            .stream()
            .filter(nodeType -> RefinedStorageApi.INSTANCE.getNetworkMonitorDeviceCategory(getDeviceType(nodeType))
                == category)
            .flatMap(nodeType -> tracker.getIds(nodeType).stream())
            .collect(Collectors.toSet());
    }

    @Override
    public Set<MonitorNodeId> getDeviceIds(final MonitorNodeTypeId typeId) {
        final NetworkNodeType nodeType = tracker.getType(typeId);
        if (nodeType == null) {
            return Set.of();
        }
        return tracker.getIds(nodeType);
    }

    @Nullable
    @SuppressWarnings("deprecation")
    private NetworkMonitorDevice toDevice(final NetworkNode node) {
        final MonitorNodeId id = requireNonNull(tracker.getId(node));
        if (!(tracker.getContainer(id) instanceof InWorldNetworkNodeContainer container)) {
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
    public void addListener(final MonitorListener monitorListener) {
        tracker.addListener(monitorListener);
    }

    @Override
    public void removeListener(final MonitorListener monitorListener) {
        tracker.removeListener(monitorListener);
    }

    @Override
    public void addNodeListener(final MonitorNodeId nodeId, final NetworkNodeListener listener) {
        tracker.addNodeListener(nodeId, listener);
    }

    @Override
    public void removeNodeListener(final MonitorNodeId nodeId, final NetworkNodeListener listener) {
        tracker.removeNodeListener(nodeId, listener);
    }

    @Nullable
    @Override
    public NetworkNodeDetails createDetails(final MonitorNodeId nodeId) {
        return tracker.createDetails(nodeId);
    }

    @Override
    public NetworkNodeDetails createDetails(final Collection<MonitorNodeId> nodeIds) {
        final MergedNetworkNodeDetails merged = tracker.mergeDetails(nodeIds);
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
}
