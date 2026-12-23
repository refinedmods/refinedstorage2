package com.refinedmods.refinedstorage.common.api.networking;

import com.refinedmods.refinedstorage.api.network.Network;

import java.util.Optional;

import org.apiguardian.api.API;

/**
 * The menu of a Network Monitor. The network is only available on the server.
 */
@API(status = API.Status.STABLE, since = "3.3.1")
public interface NetworkMonitorMenu {
    /**
     * @return the network, or empty on the client
     */
    Optional<Network> getNetwork();
}
