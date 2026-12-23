package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsElementRenderer;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsViewport;

import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

public class EnergyElementRenderer implements NetworkNodeDetailsElementRenderer<NetworkNodeDetailsElements.Energy> {
    private final ProgressElementRenderer progressRenderer = new ProgressElementRenderer();

    @Override
    public boolean isIndentable() {
        return true;
    }

    @Override
    public int getHeight(final NetworkNodeDetailsElements.Energy element, final int width) {
        return progressRenderer.getHeight(element.toProgress(), width);
    }

    @Override
    public List<ClientTooltipComponent> render(final NetworkNodeDetailsElements.Energy element,
                                               final GuiGraphicsExtractor graphics,
                                               final NetworkNodeDetailsViewport viewport,
                                               final int y,
                                               final int mouseX,
                                               final int mouseY) {
        return progressRenderer.render(element.toProgress(), graphics, viewport, y, mouseX, mouseY);
    }
}
