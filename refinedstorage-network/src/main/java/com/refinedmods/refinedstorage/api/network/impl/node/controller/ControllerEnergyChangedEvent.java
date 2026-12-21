package com.refinedmods.refinedstorage.api.network.impl.node.controller;

import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetailsOutdatedEvent;

public record ControllerEnergyChangedEvent(long stored, long capacity) implements NetworkNodeDetailsOutdatedEvent {
}
