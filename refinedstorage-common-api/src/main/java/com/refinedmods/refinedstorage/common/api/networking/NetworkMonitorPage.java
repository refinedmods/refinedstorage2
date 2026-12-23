package com.refinedmods.refinedstorage.common.api.networking;

import java.util.Collections;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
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

    /**
     * Called every tick while the page is shown.
     */
    @API(status = API.Status.STABLE, since = "3.3.1")
    default void tick() {
        // no op
    }

    /**
     * Called when the mouse is clicked in the viewport.
     *
     * @param event       the event
     * @param doubleClick whether it is a double click
     * @return whether the click is handled
     */
    @API(status = API.Status.STABLE, since = "3.3.1")
    default boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        return false;
    }

    /**
     * @param event the event
     * @return whether the release is handled
     */
    @API(status = API.Status.STABLE, since = "3.3.1")
    default boolean mouseReleased(final MouseButtonEvent event) {
        return false;
    }

    /**
     * @param event the event
     * @param dx    the moved x distance
     * @param dy    the moved y distance
     * @return whether the drag is handled
     */
    @API(status = API.Status.STABLE, since = "3.3.1")
    default boolean mouseDragged(final MouseButtonEvent event, final double dx, final double dy) {
        return false;
    }

    /**
     * Called when the mouse is scrolled in the viewport. If not handled, the page is scrolled.
     *
     * @param x       the mouse x position
     * @param y       the mouse y position
     * @param scrollX the horizontal scroll amount
     * @param scrollY the vertical scroll amount
     * @return whether the scroll is handled
     */
    @API(status = API.Status.STABLE, since = "3.3.1")
    default boolean mouseScrolled(final double x, final double y, final double scrollX, final double scrollY) {
        return false;
    }

    /**
     * Called after the focused widget of the page didn't handle the key press.
     * Return true to stop the key from being used by the screen, for example to close it.
     *
     * @param event the event
     * @return whether the key press is handled
     */
    @API(status = API.Status.STABLE, since = "3.3.1")
    default boolean keyPressed(final KeyEvent event) {
        return false;
    }

    /**
     * @param event the event
     * @return whether the typed character is handled
     */
    @API(status = API.Status.STABLE, since = "3.3.1")
    default boolean charTyped(final CharacterEvent event) {
        return false;
    }

    /**
     * Returns the widgets of the page, which are added to the screen while the page is shown.
     * A widget gets focus when it is clicked, and only the focused widget receives key presses.
     * Return the same instances on every call.
     *
     * @param width the available width
     * @return the widgets
     */
    @API(status = API.Status.STABLE, since = "3.3.1")
    default List<AbstractWidget> getWidgets(final int width) {
        return Collections.emptyList();
    }

    /**
     * Positions the widgets of {@link #getWidgets(int)}. Called every frame.
     *
     * @param viewport the visible area of the page
     * @param y        the y position of the contents, which already takes the scroll offset into account
     */
    @API(status = API.Status.STABLE, since = "3.3.1")
    default void positionWidgets(final NetworkNodeDetailsViewport viewport, final int y) {
        // no op
    }
}
