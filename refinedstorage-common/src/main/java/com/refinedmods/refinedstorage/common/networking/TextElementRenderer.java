package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsElementRenderer;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsViewport;
import com.refinedmods.refinedstorage.common.support.tooltip.SmallText;

import java.util.Collections;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.util.FormattedCharSequence;

import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.PADDING;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.TEXT_COLOR;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.getLineHeight;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.getTextScale;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.renderRightAlignedLine;

public class TextElementRenderer implements NetworkNodeDetailsElementRenderer<NetworkNodeDetailsElements.Text> {
    @Override
    public boolean isIndentable() {
        return true;
    }

    @Override
    public int getHeight(final NetworkNodeDetailsElements.Text element, final int width) {
        return getLines(element, width).size() * getLineHeight();
    }

    @Override
    public List<ClientTooltipComponent> render(final NetworkNodeDetailsElements.Text element,
                                               final GuiGraphicsExtractor graphics,
                                               final NetworkNodeDetailsViewport viewport,
                                               final int y,
                                               final int mouseX,
                                               final int mouseY) {
        int lineY = y;
        for (final FormattedCharSequence line : getLines(element, viewport.width())) {
            SmallText.render(graphics, Minecraft.getInstance().font, line, viewport.x() + PADDING, lineY, TEXT_COLOR,
                false, getTextScale());
            lineY += getLineHeight();
        }
        element.rightText().ifPresent(rightText ->
            renderRightAlignedLine(graphics, viewport.x(), y, viewport.width(), rightText));
        return Collections.emptyList();
    }

    private static List<FormattedCharSequence> getLines(final NetworkNodeDetailsElements.Text element,
                                                        final int width) {
        if (element.rightText().isPresent()) {
            return List.of(element.text().getVisualOrderText());
        }
        return Minecraft.getInstance().font.split(element.text(), (int) ((width - (PADDING * 2)) / getTextScale()));
    }
}
