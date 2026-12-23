package com.refinedmods.refinedstorage.common.api.networking;

import org.apiguardian.api.API;

/**
 * The visible area of the details or of a {@link NetworkMonitorPage} in the Network Monitor.
 *
 * @param x      the x position
 * @param width  the width
 * @param top    the y position of the top of the visible area
 * @param height the height of the visible area
 */
@API(status = API.Status.STABLE, since = "3.4.0")
public record NetworkNodeDetailsViewport(int x, int width, int top, int height) {
    /**
     * @return the y position of the bottom of the visible area
     */
    public int bottom() {
        return top + height;
    }

    /**
     * @param amount the amount to move the left side to the right
     * @return the indented viewport
     */
    public NetworkNodeDetailsViewport indent(final int amount) {
        if (amount == 0) {
            return this;
        }
        return new NetworkNodeDetailsViewport(x + amount, width - amount, top, height);
    }

    /**
     * @param y             the y position of an element
     * @param elementHeight the height of the element
     * @return whether the element is (partially) visible
     */
    public boolean isVisible(final int y, final int elementHeight) {
        return y + elementHeight > top && y < bottom();
    }
}
