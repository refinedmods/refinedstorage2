package com.refinedmods.refinedstorage.common.networking;

import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

class EnergyElementRenderer implements NetworkNodeDetailsElementRenderer<NetworkNodeDetailsElement.Energy> {
    private final ProgressElementRenderer progressRenderer;

    EnergyElementRenderer(final ProgressElementRenderer progressRenderer) {
        this.progressRenderer = progressRenderer;
    }

    @Override
    public boolean isIndentable() {
        return true;
    }

    @Override
    public int getHeight(final NetworkNodeDetailsElement.Energy element, final int width) {
        return progressRenderer.getHeight(element.toProgress(), width);
    }

    @Override
    public List<ClientTooltipComponent> render(final NetworkNodeDetailsElement.Energy element,
                                               final GuiGraphicsExtractor graphics,
                                               final NetworkNodeDetailsViewport viewport,
                                               final int y,
                                               final int mouseX,
                                               final int mouseY) {
        return progressRenderer.render(element.toProgress(), graphics, viewport, y, mouseX, mouseY);
    }
}
