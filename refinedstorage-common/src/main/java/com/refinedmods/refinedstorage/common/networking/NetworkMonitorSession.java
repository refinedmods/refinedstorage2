package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.impl.node.EnergyChangedEvent;
import com.refinedmods.refinedstorage.api.network.impl.node.StorageContentsChangedEvent;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeId;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeTypeId;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorState;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorStateListener;
import com.refinedmods.refinedstorage.api.network.node.MergedBaseNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.MergedNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.MergedNetworkNodeDetailsElement;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetailsChangedEvent;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetailsOutdatedEvent;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeListener;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeType;
import com.refinedmods.refinedstorage.common.api.networking.NetworkMonitorDeviceCategory;
import com.refinedmods.refinedstorage.common.api.networking.NetworkMonitorDeviceType;
import com.refinedmods.refinedstorage.common.api.networking.PlatformMergedNetworkNodeDetailsElement;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

public class NetworkMonitorSession implements MonitorStateListener {
    private final MonitorState state;
    private final NetworkMonitorDeviceMapper deviceMapper;
    private final NetworkMonitorSessionListener listener;
    private final Runnable onClose;
    @Nullable
    private Selection selection;

    private NetworkMonitorSession(final MonitorState state,
                                  final NetworkMonitorDeviceMapper deviceMapper,
                                  final NetworkMonitorSessionListener listener,
                                  final Runnable onClose) {
        this.state = state;
        this.deviceMapper = deviceMapper;
        this.listener = listener;
        this.onClose = onClose;
    }

    static NetworkMonitorSession open(final MonitorState state,
                                      final NetworkMonitorDeviceMapper deviceMapper,
                                      final NetworkMonitorSessionListener listener,
                                      final Runnable onClose) {
        final NetworkMonitorSession session = new NetworkMonitorSession(state, deviceMapper, listener, onClose);
        state.addListener(session);
        return session;
    }

    void select(@Nullable final NetworkMonitorSelector selector) {
        clearSelection();
        if (selector == null) {
            return;
        }
        selection = switch (selector) {
            case NetworkMonitorSelector.Device(MonitorNodeId id) -> new DeviceSelection(id);
            case NetworkMonitorSelector.Group(MonitorNodeTypeId typeId) ->
                new MergedSelection(getDeviceIds(typeId), typeId::equals);
            case NetworkMonitorSelector.Category(NetworkMonitorDeviceCategory category) ->
                new MergedSelection(getDeviceIds(category), typeId -> isInCategory(typeId, category));
        };
        selection.attach();
        selection.sendDetails();
    }

    private Set<MonitorNodeId> getDeviceIds(final MonitorNodeTypeId typeId) {
        final NetworkNodeType nodeType = state.getType(typeId);
        if (nodeType == null) {
            return Set.of();
        }
        return state.getIds(nodeType);
    }

    private Set<MonitorNodeId> getDeviceIds(final NetworkMonitorDeviceCategory category) {
        return state.getTypes()
            .stream()
            .filter(nodeType -> deviceMapper.getDeviceCategory(nodeType) == category)
            .flatMap(nodeType -> state.getIds(nodeType).stream())
            .collect(Collectors.toSet());
    }

    private boolean isInCategory(final MonitorNodeTypeId typeId, final NetworkMonitorDeviceCategory category) {
        final NetworkNodeType nodeType = state.getType(typeId);
        return nodeType != null && deviceMapper.getDeviceCategory(nodeType) == category;
    }

    private NetworkNodeDetails createMergedDetails(final Collection<MonitorNodeId> ids) {
        final MergedNetworkNodeDetails merged = state.mergeDetails(ids);
        final NetworkNodeDetails details = MergedBaseNetworkNodeDetails.toDetails(merged);
        final NetworkNodeDetailsBuilderImpl builder = new NetworkNodeDetailsBuilderImpl();
        for (final MergedNetworkNodeDetailsElement<?> element : merged.getElements()) {
            if (element instanceof PlatformMergedNetworkNodeDetailsElement<?> platformElement) {
                buildPlatformElement(platformElement, merged, builder);
            }
        }
        return builder.getElements().isEmpty() ? details : builder.build(details);
    }

    private static <T> void buildPlatformElement(final PlatformMergedNetworkNodeDetailsElement<T> element,
                                                 final MergedNetworkNodeDetails merged,
                                                 final NetworkNodeDetailsBuilderImpl builder) {
        final T elementState = merged.get(element);
        if (elementState != null) {
            element.build(elementState, merged, builder);
        }
    }

    void tick() {
        if (selection != null) {
            selection.tick();
        }
    }

    void close() {
        clearSelection();
        state.removeListener(this);
        onClose.run();
    }

    private void clearSelection() {
        if (selection != null) {
            selection.detach();
            selection = null;
        }
    }

    @Override
    public void onNodeTracked(final MonitorNodeId id, final MonitorNodeTypeId typeId) {
        if (selection != null) {
            selection.onNodeTracked(id, typeId);
        }
        final NetworkMonitorDevice device = deviceMapper.getDevice(id);
        if (device == null) {
            return;
        }
        final NetworkMonitorDeviceType type = deviceMapper.getDeviceType(typeId);
        if (type == null) {
            return;
        }
        listener.onDeviceAdded(typeId, type, device);
    }

    @Override
    public void onNodeUntracked(final MonitorNodeId id) {
        if (selection != null) {
            selection.onNodeUntracked(id);
        }
        listener.onDeviceRemoved(id);
    }

    @Override
    public void onActiveChanged(final boolean newActive) {
        listener.onActiveChanged(newActive);
    }

    private void forward(final MonitorNodeId id, final Object event) {
        switch (event) {
            case StorageContentsChangedEvent(var resource, long change, long stored, long capacity)
                when resource instanceof PlatformResourceKey platformResource ->
                listener.onDetailsResourceChanged(platformResource, change, stored, capacity);
            case EnergyChangedEvent(long stored, long capacity) -> listener.onDetailsEnergyChanged(stored, capacity);
            case NetworkNodeDetailsChangedEvent(long energyUsage, boolean active) ->
                listener.onDeviceUpdated(id, energyUsage, active);
            default -> {
                // no op
            }
        }
    }

    private interface Selection {
        void attach();

        void detach();

        void sendDetails();

        void onNodeTracked(MonitorNodeId id, MonitorNodeTypeId typeId);

        void onNodeUntracked(MonitorNodeId id);

        void tick();
    }

    private class DeviceSelection implements Selection {
        private final MonitorNodeId deviceId;
        private final NetworkNodeListener nodeListener;
        private boolean dirty;

        private DeviceSelection(final MonitorNodeId deviceId) {
            this.deviceId = deviceId;
            this.nodeListener = this::onEvent;
        }

        private void onEvent(final Object event) {
            if (event instanceof NetworkNodeDetailsOutdatedEvent) {
                dirty = true;
            } else {
                forward(deviceId, event);
            }
        }

        @Override
        public void attach() {
            state.addNodeListener(deviceId, nodeListener);
        }

        @Override
        public void detach() {
            state.removeNodeListener(deviceId, nodeListener);
        }

        @Override
        public void sendDetails() {
            dirty = false;
            final NetworkNodeDetails details = state.createDetails(deviceId);
            if (details != null) {
                listener.onDetailsChanged(deviceId, details);
            }
        }

        @Override
        public void onNodeTracked(final MonitorNodeId id, final MonitorNodeTypeId typeId) {
            // no op
        }

        @Override
        public void onNodeUntracked(final MonitorNodeId id) {
            // no op
        }

        @Override
        public void tick() {
            if (dirty) {
                sendDetails();
            }
        }
    }

    private class MergedSelection implements Selection {
        private final Set<MonitorNodeId> initialDeviceIds;
        private final Predicate<MonitorNodeTypeId> isPartOfSelection;
        private final Map<MonitorNodeId, NetworkNodeListener> nodeListeners = new HashMap<>();
        private long stored;
        private long capacity;
        private boolean hasStorageContents;
        private boolean dirty;

        private MergedSelection(final Set<MonitorNodeId> initialDeviceIds,
                                final Predicate<MonitorNodeTypeId> isPartOfSelection) {
            this.initialDeviceIds = initialDeviceIds;
            this.isPartOfSelection = isPartOfSelection;
        }

        @Override
        public void attach() {
            initialDeviceIds.forEach(this::attach);
        }

        private void attach(final MonitorNodeId id) {
            final NetworkNodeListener nodeListener = event -> onEvent(id, event);
            nodeListeners.put(id, nodeListener);
            state.addNodeListener(id, nodeListener);
        }

        private void onEvent(final MonitorNodeId id, final Object event) {
            switch (event) {
                case StorageContentsChangedEvent(var resource, long change, _, _) -> {
                    if (!hasStorageContents) {
                        return;
                    }
                    stored += change;
                    forward(id, new StorageContentsChangedEvent(resource, change, stored, capacity));
                }
                case NetworkNodeDetailsChangedEvent detailsChangedEvent -> {
                    forward(id, detailsChangedEvent);
                    dirty = true;
                }
                case NetworkNodeDetailsOutdatedEvent _, EnergyChangedEvent _ -> dirty = true;
                default -> forward(id, event);
            }
        }

        @Override
        public void detach() {
            nodeListeners.forEach(state::removeNodeListener);
            nodeListeners.clear();
        }

        @Override
        public void sendDetails() {
            final NetworkNodeDetails details = createMergedDetails(nodeListeners.keySet());
            hasStorageContents = details instanceof PlatformNetworkNodeDetails platformDetails
                && platformDetails.getStorageContents().isPresent();
            if (details instanceof PlatformNetworkNodeDetails platformDetails) {
                platformDetails.getProgress().ifPresent(progress -> {
                    stored = progress.stored();
                    capacity = progress.capacity();
                });
            }
            dirty = false;
            listener.onDetailsChanged(null, details);
        }

        @Override
        public void onNodeTracked(final MonitorNodeId id, final MonitorNodeTypeId typeId) {
            if (isPartOfSelection.test(typeId)) {
                attach(id);
                dirty = true;
            }
        }

        @Override
        public void onNodeUntracked(final MonitorNodeId id) {
            if (nodeListeners.remove(id) != null) {
                dirty = true;
            }
        }

        @Override
        public void tick() {
            if (dirty) {
                sendDetails();
            }
        }
    }
}
