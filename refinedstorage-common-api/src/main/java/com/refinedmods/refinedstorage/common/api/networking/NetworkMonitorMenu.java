package com.refinedmods.refinedstorage.common.api.networking;

import com.refinedmods.refinedstorage.api.network.Network;

import java.util.Optional;

import org.apiguardian.api.API;

/**
 * The menu of a Network Monitor, both of the block and of the wireless item.
 * Use it in the server-side handler of your own packets to find the network that a {@link NetworkMonitorPage}
 * shows: check whether the open menu of the player, {@code player.containerMenu}, is a {@link NetworkMonitorMenu}.
 */
@API(status = API.Status.STABLE, since = "3.4.0")
public interface NetworkMonitorMenu {
    /**
     * Only available on the server. The network is returned even if the Network Monitor isn't active.
     *
     * @return the network of the Network Monitor, or empty on the client or if it isn't connected to a network
     */
    Optional<Network> getNetwork();
}
