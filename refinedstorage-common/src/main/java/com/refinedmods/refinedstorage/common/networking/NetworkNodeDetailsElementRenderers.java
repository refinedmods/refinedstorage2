package com.refinedmods.refinedstorage.common.networking;

import java.util.HashMap;
import java.util.Map;

import static java.util.Objects.requireNonNull;

class NetworkNodeDetailsElementRenderers {
    private final Map<Class<? extends NetworkNodeDetailsElement>, NetworkNodeDetailsElementRenderer<?>> renderers =
        new HashMap<>();

    <T extends NetworkNodeDetailsElement> void register(final Class<T> elementClass,
                                                        final NetworkNodeDetailsElementRenderer<T> renderer) {
        renderers.put(elementClass, renderer);
    }

    @SuppressWarnings("unchecked")
    <T extends NetworkNodeDetailsElement> NetworkNodeDetailsElementRenderer<T> get(final T element) {
        return (NetworkNodeDetailsElementRenderer<T>) requireNonNull(renderers.get(element.getClass()),
            () -> "No renderer registered for " + element.getClass());
    }
}
