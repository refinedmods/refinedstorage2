package com.refinedmods.refinedstorage.api.network.node;

import org.apiguardian.api.API;

/**
 * The energy usage and the activeness of multiple network nodes, merged together.
 * Every {@link NetworkNodeDetailsProvider} should merge into {@link #ELEMENT}, so that it counts towards the totals
 * of a device group or category in the Network Monitor.
 */
@API(status = API.Status.STABLE, since = "3.3.0")
public final class MergedBaseNetworkNodeDetails {
    /**
     * The element to merge the energy usage and the activeness into.
     */
    public static final MergedNetworkNodeDetailsElement<MergedBaseNetworkNodeDetails> ELEMENT =
        MergedBaseNetworkNodeDetails::new;

    private long energyUsage;
    private boolean active;

    private MergedBaseNetworkNodeDetails() {
    }

    /**
     * Creates details from the merged energy usage and activeness.
     *
     * @param merged the merged details
     * @return the details, with the summed energy usage, and active if any of the nodes is active
     */
    public static NetworkNodeDetails toDetails(final MergedNetworkNodeDetails merged) {
        final MergedBaseNetworkNodeDetails base = merged.getOrCreate(ELEMENT);
        return new NetworkNodeDetails(base.energyUsage, base.active);
    }

    /**
     * Merges the energy usage and the activeness of a node.
     *
     * @param nodeEnergyUsage the energy usage of the node, added to the total
     * @param nodeActive      whether the node is active, the merged details are active if any node is active
     */
    public void merge(final long nodeEnergyUsage, final boolean nodeActive) {
        this.energyUsage += nodeEnergyUsage;
        this.active |= nodeActive;
    }

    /**
     * @return the summed energy usage
     */
    public long getEnergyUsage() {
        return energyUsage;
    }

    /**
     * @return whether any of the merged nodes is active
     */
    public boolean isActive() {
        return active;
    }
}
