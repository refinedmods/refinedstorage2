package com.refinedmods.refinedstorage.common.api.support.network.item;

import com.refinedmods.refinedstorage.api.network.Network;

import java.util.Optional;

import org.apiguardian.api.API;

@API(status = API.Status.STABLE, since = "2.0.0-milestone.3.1")
public interface NetworkItemContext {
    Optional<Network> resolveNetwork(boolean force);

    default Optional<Network> resolveNetwork() {
        return resolveNetwork(false);
    }

    /**
     * Returns whether the item is bound to a network. An unbound item never finds a network.
     *
     * @return true if the item is bound to a network, true by default
     */
    @API(status = API.Status.STABLE, since = "3.6.0")
    default boolean isBound() {
        return true;
    }

    /**
     * Returns whether the network is loaded, but the player is out of its range, so that
     * {@link #resolveNetwork()} finds no network.
     *
     * @return true if the player is out of range of a loaded network, false by default
     */
    @API(status = API.Status.STABLE, since = "3.6.0")
    default boolean isOutOfRange() {
        return false;
    }

    boolean isActive();

    void drainEnergy(long amount);
}
