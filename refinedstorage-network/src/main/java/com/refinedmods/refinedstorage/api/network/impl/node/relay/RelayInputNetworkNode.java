package com.refinedmods.refinedstorage.api.network.impl.node.relay;

import com.refinedmods.refinedstorage.api.autocrafting.Pattern;
import com.refinedmods.refinedstorage.api.autocrafting.task.ExternalPatternSinkId;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.impl.node.ConfigurableEnergyNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.EnergyChangedEvent;
import com.refinedmods.refinedstorage.api.network.impl.node.StorageContentsChangedEvent;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeListener;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeType;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.resource.filter.FilterMode;
import com.refinedmods.refinedstorage.api.storage.AccessMode;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.UnaryOperator;

import org.jspecify.annotations.Nullable;

public class RelayInputNetworkNode extends ConfigurableEnergyNetworkNode {
    private static final int ENERGY_CHANGE_NOTIFICATION_INTERVAL = 5;
    private static final long NOT_NOTIFIED = -1;

    private final Set<RelayComponentType<?>> componentTypes = new HashSet<>();
    private final RelayOutputListener outputListener = (resource, change, totalStored) ->
        notifyListeners(new StorageContentsChangedEvent(resource, change, totalStored, 0));
    private int ticks;
    private long notifiedEnergyStored = NOT_NOTIFIED;
    private long notifiedEnergyCapacity = NOT_NOTIFIED;

    @Nullable
    private RelayOutputNetworkNode outputNode;

    public RelayInputNetworkNode(final NetworkNodeType type, final long energyUsage) {
        super(type, energyUsage);
    }

    @Override
    public void setNetwork(@Nullable final Network network) {
        super.setNetwork(network);
        updateComponents();
    }

    @Override
    protected void onActiveChanged(final boolean newActive) {
        super.onActiveChanged(newActive);
        updateComponents();
    }

    @Override
    public void addListener(final NetworkNodeListener listener) {
        super.addListener(listener);
        notifiedEnergyStored = NOT_NOTIFIED;
        notifiedEnergyCapacity = NOT_NOTIFIED;
    }

    public void setOutputNode(@Nullable final RelayOutputNetworkNode outputNode) {
        if (this.outputNode != null) {
            this.outputNode.setListener(null);
        }
        this.outputNode = outputNode;
        if (outputNode != null) {
            outputNode.setListener(outputListener);
        }
    }

    @Override
    public void doWork() {
        super.doWork();
        if (++ticks % ENERGY_CHANGE_NOTIFICATION_INTERVAL == 0) {
            notifyEnergyChanged();
        }
    }

    private void notifyEnergyChanged() {
        if (!hasListeners() || outputNode == null) {
            return;
        }
        final long stored = outputNode.getStored();
        final long capacity = outputNode.getCapacity();
        if (stored == notifiedEnergyStored && capacity == notifiedEnergyCapacity) {
            return;
        }
        notifiedEnergyStored = stored;
        notifiedEnergyCapacity = capacity;
        notifyListeners(new EnergyChangedEvent(stored, capacity));
    }

    @Override
    public NetworkNodeDetails createDetails() {
        if (outputNode == null) {
            return super.createDetails();
        }
        final List<Pattern> exposedPatterns = new ArrayList<>(outputNode.getExposedPatterns());
        exposedPatterns.sort(Comparator.comparing(Pattern::id));
        return new RelayNetworkNodeDetails(
            getEnergyUsage(),
            isActive(),
            outputNode.getStored(),
            outputNode.getCapacity(),
            outputNode.getExposedStored(),
            List.copyOf(outputNode.getExposedResources()),
            exposedPatterns
        );
    }

    public void setComponentTypes(final Set<RelayComponentType<?>> componentTypes) {
        this.componentTypes.clear();
        this.componentTypes.addAll(componentTypes);
        updateComponents();
    }

    public void updateComponentType(final RelayComponentType<?> componentType, final boolean enabled) {
        if (enabled) {
            componentTypes.add(componentType);
        } else {
            componentTypes.remove(componentType);
        }
        updateComponents();
    }

    private void updateComponents() {
        if (outputNode == null) {
            return;
        }
        final boolean valid = network != null && isActive();
        for (final RelayComponentType<?> componentType : RelayComponentType.ALL) {
            if (!componentTypes.contains(componentType) || !valid) {
                componentType.remove(outputNode);
            } else {
                componentType.apply(network, outputNode);
            }
        }
    }

    public void setAccessMode(final AccessMode accessMode) {
        if (outputNode != null) {
            outputNode.setAccessMode(accessMode);
        }
    }

    public void setInsertPriority(final int insertPriority) {
        if (outputNode != null) {
            outputNode.setInsertPriority(insertPriority);
        }
    }

    public void setExtractPriority(final int extractPriority) {
        if (outputNode != null) {
            outputNode.setExtractPriority(extractPriority);
        }
    }

    public void setFilters(final Set<ResourceKey> filters) {
        if (outputNode != null) {
            outputNode.setFilters(filters);
        }
    }

    public void setFilterMode(final FilterMode filterMode) {
        if (outputNode != null) {
            outputNode.setFilterMode(filterMode);
        }
    }

    public void setFilterNormalizer(final UnaryOperator<ResourceKey> normalizer) {
        if (outputNode != null) {
            outputNode.setFilterNormalizer(normalizer);
        }
    }

    public void setId(final ExternalPatternSinkId id) {
        if (outputNode != null) {
            outputNode.setId(id);
        }
    }

    public boolean hasComponentType(final RelayComponentType<?> componentType) {
        return componentTypes.contains(componentType);
    }

}
