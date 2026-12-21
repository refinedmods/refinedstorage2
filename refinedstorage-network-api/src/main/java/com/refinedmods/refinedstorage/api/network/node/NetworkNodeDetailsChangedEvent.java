package com.refinedmods.refinedstorage.api.network.node;

import org.apiguardian.api.API;

/**
 * Notifies a {@link NetworkNodeListener} that the energy usage or the activeness of a network node has changed.
 * This updates the energy usage and the activeness of a single network node, without creating its other details
 * again. Details that are merged from multiple network nodes are merged again.
 *
 * @param energyUsage the new energy usage
 * @param active      whether the node is active
 */
@API(status = API.Status.STABLE, since = "3.3.0")
public record NetworkNodeDetailsChangedEvent(long energyUsage, boolean active) {
}
