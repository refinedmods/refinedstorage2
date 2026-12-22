package com.refinedmods.refinedstorage.api.network.node;

import org.apiguardian.api.API;

/**
 * A snapshot of the details of a network node, as shown in the Network Monitor.
 * Only the energy usage and the activeness are sent to the client.
 * To show more, wrap the details with the platform specific details builder of the common API.
 */
@API(status = API.Status.STABLE, since = "3.3.0")
public class NetworkNodeDetails {
    private long energyUsage;
    private boolean active;

    /**
     * @param energyUsage the energy usage of the node
     * @param active      whether the node is active
     */
    public NetworkNodeDetails(final long energyUsage, final boolean active) {
        this.energyUsage = energyUsage;
        this.active = active;
    }

    /**
     * Updates the energy usage and the activeness, without creating a new snapshot of the other details.
     *
     * @param newEnergyUsage the new energy usage
     * @param newActive      whether the node is active
     */
    public void update(final long newEnergyUsage, final boolean newActive) {
        this.energyUsage = newEnergyUsage;
        this.active = newActive;
    }

    /**
     * @return the energy usage of the node
     */
    public long getEnergyUsage() {
        return energyUsage;
    }

    /**
     * @return whether the node is active
     */
    public boolean isActive() {
        return active;
    }
}
