package com.refinedmods.refinedstorage.common.api.networking;

import net.minecraft.world.inventory.AbstractContainerMenu;
import org.apiguardian.api.API;

/**
 * Creates a {@link NetworkNodeDetailsElementRenderer} for every Network Monitor screen that is opened.
 *
 * @param <T> the element
 */
@API(status = API.Status.STABLE, since = "3.4.0")
@FunctionalInterface
public interface NetworkNodeDetailsElementRendererFactory<T extends NetworkNodeDetailsElement> {
    /**
     * @param menu the menu of the Network Monitor screen
     * @return a new renderer
     */
    NetworkNodeDetailsElementRenderer<T> create(AbstractContainerMenu menu);
}
