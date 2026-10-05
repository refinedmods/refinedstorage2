package com.refinedmods.refinedstorage.common.api.networking;

import com.refinedmods.refinedstorage.api.network.node.MergedNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.MergedNetworkNodeDetailsElement;

import org.apiguardian.api.API;

/**
 * A {@link MergedNetworkNodeDetailsElement} that adds its merged state to the details that are shown in the
 * Network Monitor, when multiple nodes are shown at once (for a device group or category).
 *
 * @param <T> the merged state
 */
@API(status = API.Status.STABLE, since = "3.3.0")
public interface PlatformMergedNetworkNodeDetailsElement<T> extends MergedNetworkNodeDetailsElement<T> {
    /**
     * Adds the merged state to the details.
     *
     * @param state   the merged state
     * @param merged  all the merged details, to read the state of other elements
     *                (like elements of the network nodes themselves)
     * @param builder the builder
     */
    void build(T state, MergedNetworkNodeDetails merged, NetworkNodeDetailsBuilder builder);
}
