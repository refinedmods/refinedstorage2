package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsElementRenderer;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsViewport;

import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.PADDING;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.getSlotsHeight;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.renderItemSlots;

public class ItemsElementRenderer implements NetworkNodeDetailsElementRenderer<NetworkNodeDetailsElements.Items> {
    @Override
    public int getHeight(final NetworkNodeDetailsElements.Items element, final int width) {
        return getSlotsHeight(element.items().size()) + PADDING;
    }

    @Override
    public List<ClientTooltipComponent> render(final NetworkNodeDetailsElements.Items element,
                                               final GuiGraphicsExtractor graphics,
                                               final NetworkNodeDetailsViewport viewport,
                                               final int y,
                                               final int mouseX,
                                               final int mouseY) {
        return renderItemSlots(graphics, viewport.x(), y, mouseX, mouseY, element.items());
    }
}
