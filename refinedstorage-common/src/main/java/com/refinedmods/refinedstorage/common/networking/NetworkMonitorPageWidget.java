package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.common.api.networking.NetworkMonitorPage;
import com.refinedmods.refinedstorage.common.support.tooltip.SmallText;
import com.refinedmods.refinedstorage.common.support.widget.TextMarquee;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;

import static com.refinedmods.refinedstorage.common.support.Colors.TEXT_LIGHT;

class NetworkMonitorPageWidget extends Button {
    private static final int WIDTH = 64;
    private static final int HEIGHT = 18;

    private final NetworkMonitorPage page;
    private final TextMarquee text;
    private boolean outOfFrame;

    NetworkMonitorPageWidget(final int x, final int y, final NetworkMonitorPage page, final Runnable onPress) {
        super(x, y, WIDTH, HEIGHT, page.getName(), _ -> onPress.run(), DEFAULT_NARRATION);
        this.page = page;
        this.text = new TextMarquee(
            page.getName(),
            WIDTH - 4 - 4,
            TEXT_LIGHT,
            true,
            TextMarquee.Style.SMALL
        );
    }

    NetworkMonitorPage getPage() {
        return page;
    }

    void setOutOfFrame(final boolean outOfFrame) {
        this.outOfFrame = outOfFrame;
    }

    @Override
    public int getHeight() {
        if (!visible) {
            return 0;
        }
        return super.getHeight();
    }

    @Override
    protected void extractContents(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY,
                                   final float partialTicks) {
        if (outOfFrame) {
            return;
        }
        extractDefaultSprite(graphics);
        final int yOffset = SmallText.isSmall() ? 6 : 3;
        final int textX = getX() + 4;
        final int textY = getY() + yOffset;
        text.updateStateAndRender(graphics, textX, textY, Minecraft.getInstance().font, isHovered, partialTicks);
    }
}
