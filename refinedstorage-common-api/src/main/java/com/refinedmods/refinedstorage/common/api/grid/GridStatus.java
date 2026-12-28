package com.refinedmods.refinedstorage.common.api.grid;

import org.apiguardian.api.API;

/**
 * Whether a {@link Grid} can be used, and if not, why.
 */
@API(status = API.Status.STABLE, since = "3.6.0")
public enum GridStatus {
    /**
     * The grid can be used.
     */
    ACTIVE,
    /**
     * The grid is turned off, for example by its redstone mode, or for a reason that isn't known.
     */
    INACTIVE,
    /**
     * The grid itself is out of energy, such as a wireless or portable grid with an empty battery.
     */
    OUT_OF_ENERGY,
    /**
     * The grid has no disk to show the resources of, such as a portable grid.
     */
    DISK_MISSING,
    /**
     * The network of the grid doesn't have enough energy.
     */
    NETWORK_OUT_OF_ENERGY,
    /**
     * The grid isn't bound to a network, such as an unbound wireless grid.
     */
    UNBOUND,
    /**
     * The network of the grid can't be reached because it isn't loaded, such as for a wireless grid.
     */
    NETWORK_UNREACHABLE,
    /**
     * The network of the grid is loaded, but the player is out of its wireless range.
     */
    NETWORK_OUT_OF_RANGE
}
