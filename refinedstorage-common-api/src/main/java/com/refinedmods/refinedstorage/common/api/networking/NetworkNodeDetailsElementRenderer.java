package com.refinedmods.refinedstorage.common.api.networking;

import java.util.Collections;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import org.apiguardian.api.API;

/**
 * Renders a {@link NetworkNodeDetailsElement} in the details of the Network Monitor.
 * A renderer is created for every Network Monitor screen that is opened, so it can keep state for that screen.
 *
 * @param <T> the element
 */
@API(status = API.Status.STABLE, since = "3.3.1")
public interface NetworkNodeDetailsElementRenderer<T extends NetworkNodeDetailsElement> {
    /**
     * @param element the element
     * @param width   the available width
     * @return the height of the element
     */
    int getHeight(T element, int width);

    /**
     * Renders the element. Only called when the element is (partially) visible in the viewport.
     *
     * @param element  the element
     * @param graphics the graphics
     * @param viewport the visible area of the details, already indented if the element is indented
     * @param y        the y position of the element
     * @param mouseX   the mouse x position, or {@link Integer#MIN_VALUE} if the mouse isn't in the viewport
     * @param mouseY   the mouse y position, or {@link Integer#MIN_VALUE} if the mouse isn't in the viewport
     * @return the tooltip to show, or an empty list for no tooltip
     */
    List<ClientTooltipComponent> render(T element,
                                        GuiGraphicsExtractor graphics,
                                        NetworkNodeDetailsViewport viewport,
                                        int y,
                                        int mouseX,
                                        int mouseY);

    /**
     * @return whether the element is moved to the right when it is added as indented
     */
    default boolean isIndentable() {
        return false;
    }

    /**
     * Returns the widgets of the element, which are added to the screen when the element is shown.
     * Return the same instances on every call, so they aren't recreated when the details update.
     *
     * @param width the available width
     * @return the widgets
     */
    default List<AbstractWidget> getWidgets(final int width) {
        return Collections.emptyList();
    }

    /**
     * Positions the widgets of {@link #getWidgets(int)}. Called on every frame, even when the element isn't visible.
     *
     * @param viewport the visible area of the details
     * @param y        the y position of the element
     */
    default void positionWidgets(final NetworkNodeDetailsViewport viewport, final int y) {
        // no op
    }
}
