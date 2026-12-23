package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsElementRenderer;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsViewport;
import com.refinedmods.refinedstorage.common.support.widget.ProgressBarWidget;

import java.util.Collections;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.MutableComponent;

import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.PADDING;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.TEXT_COLOR;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.getLineHeight;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.renderLine;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createStoredWithCapacityTranslation;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.format;

public class ProgressElementRenderer implements NetworkNodeDetailsElementRenderer<NetworkNodeDetailsElements.Progress> {
    private static final int BAR_HEIGHT = 16;

    @Override
    public boolean isIndentable() {
        return true;
    }

    @Override
    public int getHeight(final NetworkNodeDetailsElements.Progress element, final int width) {
        return getLineHeight() + BAR_HEIGHT + PADDING;
    }

    @Override
    public List<ClientTooltipComponent> render(final NetworkNodeDetailsElements.Progress element,
                                               final GuiGraphicsExtractor graphics,
                                               final NetworkNodeDetailsViewport viewport,
                                               final int y,
                                               final int mouseX,
                                               final int mouseY) {
        renderLine(graphics, viewport.x(), y, getStoredText(element).withColor(TEXT_COLOR));
        ProgressBarWidget.renderHorizontal(graphics, viewport.x() + PADDING, y + getLineHeight(),
            viewport.width() - (PADDING * 2), BAR_HEIGHT, element.getProgress());
        return Collections.emptyList();
    }

    private static MutableComponent getStoredText(final NetworkNodeDetailsElements.Progress element) {
        if (!element.hasCapacity()) {
            return createTranslation("misc", "stored", format(element.stored()));
        }
        return createStoredWithCapacityTranslation(element.stored(), element.capacity(), element.getProgress(),
            TEXT_COLOR);
    }
}
