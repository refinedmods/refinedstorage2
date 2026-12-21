package com.refinedmods.refinedstorage.common.networking;

import java.util.Collections;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

interface NetworkNodeDetailsElementRenderer<T extends NetworkNodeDetailsElement> {
    int getHeight(T element, int width);

    List<ClientTooltipComponent> render(T element, GuiGraphicsExtractor graphics, NetworkNodeDetailsViewport viewport,
                                        int y, int mouseX, int mouseY);

    default boolean isIndentable() {
        return false;
    }

    default List<AbstractWidget> getWidgets(final int width) {
        return Collections.emptyList();
    }

    default void positionWidgets(final NetworkNodeDetailsViewport viewport, final int y) {
        // no op
    }
}
