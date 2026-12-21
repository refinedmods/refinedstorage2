package com.refinedmods.refinedstorage.common.api.networking;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.apiguardian.api.API;

/**
 * A page of the Network Monitor, opened with a button above the devices.
 * A page only exists on the client. To show data of the server, send it with your own packets, for example
 * from {@link #onOpened()} until {@link #onClosed()}.
 * Register a {@link NetworkMonitorPageFactory} in
 * {@link com.refinedmods.refinedstorage.common.api.RefinedStorageClientApi#registerNetworkMonitorPage}.
 */
@API(status = API.Status.STABLE, since = "3.3.0")
public interface NetworkMonitorPage {
    /**
     * @return the name, shown on the button of the page
     */
    Component getName();

    /**
     * Called when the page is shown.
     */
    default void onOpened() {
        // no op
    }

    /**
     * Called when the page is no longer shown, because something else is selected or the screen is closed.
     */
    default void onClosed() {
        // no op
    }

    /**
     * Called every frame, the scrollbar is updated when the height changes.
     *
     * @param width the available width
     * @return the height of the contents of the page
     */
    int getHeight(int width);

    /**
     * Renders the contents of the page. The contents are clipped to the visible area.
     *
     * @param graphics the graphics
     * @param x        the x position
     * @param y        the y position, which already takes the scroll offset into account
     * @param width    the available width
     * @param mouseX   the mouse x position
     * @param mouseY   the mouse y position
     */
    void render(GuiGraphicsExtractor graphics, int x, int y, int width, int mouseX, int mouseY);
}
