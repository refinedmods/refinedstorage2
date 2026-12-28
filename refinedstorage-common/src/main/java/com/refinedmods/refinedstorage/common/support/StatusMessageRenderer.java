package com.refinedmods.refinedstorage.common.support;

import java.util.List;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import static com.refinedmods.refinedstorage.common.support.Colors.textError;

public final class StatusMessageRenderer {
    private static final int PADDING = 6;

    private StatusMessageRenderer() {
    }

    public static void render(final GuiGraphicsExtractor graphics,
                              final Font font,
                              final Component message,
                              final int x1,
                              final int y1,
                              final int x2,
                              final int y2,
                              final int backgroundColor) {
        graphics.fill(x1, y1, x2, y2, backgroundColor);
        final List<FormattedCharSequence> lines = font.split(message, x2 - x1 - (PADDING * 2));
        final int textHeight = lines.size() * font.lineHeight;
        int y = y1 + ((y2 - y1 - textHeight) / 2);
        for (final FormattedCharSequence line : lines) {
            final int x = x1 + ((x2 - x1) - font.width(line)) / 2;
            graphics.text(font, line, x, y, textError, true);
            y += font.lineHeight;
        }
    }
}
