package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.common.api.RefinedStorageClientApi;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsElementRenderer;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsViewport;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceRendering;
import com.refinedmods.refinedstorage.common.support.ResourceSlotRendering;

import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.PADDING;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.getSlotX;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.getSlotY;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.getSlotsHeight;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.renderResourceSlots;

public class ResourceAmountsElementRenderer
    implements NetworkNodeDetailsElementRenderer<NetworkNodeDetailsElements.ResourceAmounts> {
    @Override
    public int getHeight(final NetworkNodeDetailsElements.ResourceAmounts element, final int width) {
        return getSlotsHeight(element.resources().size()) + PADDING;
    }

    @Override
    public List<ClientTooltipComponent> render(final NetworkNodeDetailsElements.ResourceAmounts element,
                                               final GuiGraphicsExtractor graphics,
                                               final NetworkNodeDetailsViewport viewport,
                                               final int y,
                                               final int mouseX,
                                               final int mouseY) {
        final List<ClientTooltipComponent> tooltip = renderResourceSlots(graphics, viewport.x(), y, mouseX, mouseY,
            element.resources().stream().map(resource -> resource.map(ResourceAmount::resource)).toList());
        for (int i = 0; i < element.resources().size(); ++i) {
            final ResourceAmount resource = element.resources().get(i).orElse(null);
            if (resource == null) {
                continue;
            }
            final ResourceRendering rendering = RefinedStorageClientApi.INSTANCE.getResourceRendering(
                resource.resource().getClass()
            );
            ResourceSlotRendering.renderAmount(graphics, getSlotX(viewport.x(), i) + 1, getSlotY(y, i) + 1,
                resource.amount(), rendering);
        }
        return tooltip;
    }
}
