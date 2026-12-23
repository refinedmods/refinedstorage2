package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.common.api.RefinedStorageClientApi;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsElement;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsElementRenderer;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.world.inventory.AbstractContainerMenu;

import static java.util.Objects.requireNonNull;

class NetworkNodeDetailsElementRenderers {
    private final Map<Class<? extends NetworkNodeDetailsElement>, NetworkNodeDetailsElementRenderer<?>> renderers =
        new HashMap<>();

    NetworkNodeDetailsElementRenderers(final AbstractContainerMenu menu) {
        RefinedStorageClientApi.INSTANCE.getNetworkNodeDetailsElementRenderers().forEach(
            (elementClass, factory) -> renderers.put(elementClass, factory.create(menu))
        );
    }

    @SuppressWarnings("unchecked")
    <T extends NetworkNodeDetailsElement> NetworkNodeDetailsElementRenderer<T> get(final T element) {
        return (NetworkNodeDetailsElementRenderer<T>) requireNonNull(renderers.get(element.getClass()),
            () -> "No renderer registered for " + element.getClass());
    }
}
