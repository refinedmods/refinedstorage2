package com.refinedmods.refinedstorage.api.network.impl.node.relay;

import com.refinedmods.refinedstorage.api.autocrafting.Pattern;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;

import java.util.List;

public class RelayNetworkNodeDetails extends NetworkNodeDetails {
    private final long energyStored;
    private final long energyCapacity;
    private final long exposedStored;
    private final List<ResourceAmount> exposedResources;
    private final List<Pattern> exposedPatterns;

    public RelayNetworkNodeDetails(final long energyUsage,
                                   final boolean active,
                                   final long energyStored,
                                   final long energyCapacity,
                                   final long exposedStored,
                                   final List<ResourceAmount> exposedResources,
                                   final List<Pattern> exposedPatterns) {
        super(energyUsage, active);
        this.energyStored = energyStored;
        this.energyCapacity = energyCapacity;
        this.exposedStored = exposedStored;
        this.exposedResources = List.copyOf(exposedResources);
        this.exposedPatterns = List.copyOf(exposedPatterns);
    }

    public long getEnergyStored() {
        return energyStored;
    }

    public long getEnergyCapacity() {
        return energyCapacity;
    }

    public long getExposedStored() {
        return exposedStored;
    }

    public List<ResourceAmount> getExposedResources() {
        return exposedResources;
    }

    public List<Pattern> getExposedPatterns() {
        return exposedPatterns;
    }
}
