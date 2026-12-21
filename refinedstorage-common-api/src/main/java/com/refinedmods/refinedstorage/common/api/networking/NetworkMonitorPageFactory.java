package com.refinedmods.refinedstorage.common.api.networking;

import net.minecraft.world.inventory.AbstractContainerMenu;
import org.apiguardian.api.API;

/**
 * Creates a {@link NetworkMonitorPage} for every Network Monitor screen that is opened.
 */
@API(status = API.Status.STABLE, since = "3.3.0")
@FunctionalInterface
public interface NetworkMonitorPageFactory {
    /**
     * @param menu the menu of the Network Monitor screen
     * @return a new page
     */
    NetworkMonitorPage create(AbstractContainerMenu menu);
}
