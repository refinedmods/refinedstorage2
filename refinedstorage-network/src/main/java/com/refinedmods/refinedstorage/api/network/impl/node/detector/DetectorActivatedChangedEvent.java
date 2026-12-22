package com.refinedmods.refinedstorage.api.network.impl.node.detector;

import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetailsOutdatedEvent;

public record DetectorActivatedChangedEvent(boolean activated) implements NetworkNodeDetailsOutdatedEvent {
}
