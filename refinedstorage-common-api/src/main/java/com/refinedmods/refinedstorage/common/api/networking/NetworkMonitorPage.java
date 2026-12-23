package com.refinedmods.refinedstorage.common.api.networking;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.apiguardian.api.API;

/**
 * A page of the Network Monitor, opened with a button above the devices.
 * A page only exists on the client. To show data of the server, send it with your own packets, for example
 * from {@link #onOpened()} until {@link #onClosed()}. On the server, {@link NetworkMonitorMenu} gives the network.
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
     * Renders the contents of the page. The contents are clipped to the visible area,
     * use the viewport to skip rendering what isn't visible.
     *
     * @param graphics the graphics
     * @param viewport the visible area of the page
     * @param y        the y position of the contents, which already takes the scroll offset into account
     * @param mouseX   the mouse x position, or {@link Integer#MIN_VALUE} if the mouse isn't in the viewport
     * @param mouseY   the mouse y position, or {@link Integer#MIN_VALUE} if the mouse isn't in the viewport
     */
    void render(GuiGraphicsExtractor graphics, NetworkNodeDetailsViewport viewport, int y, int mouseX, int mouseY);
}
