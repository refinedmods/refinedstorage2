package com.refinedmods.refinedstorage.api.network.node;

import org.apiguardian.api.API;

/**
 * Implemented by events that make the details of a network node outdated.
 * When a {@link NetworkNodeListener} is notified of such an event, the details are created again with
 * {@link NetworkNodeDetailsProvider#createDetails()}.
 * Use {@link NetworkNodeDetailsChangedEvent} instead if only the energy usage or the activeness has changed.
 */
@API(status = API.Status.STABLE, since = "3.3.0")
public interface NetworkNodeDetailsOutdatedEvent {
}
