package com.refinedmods.refinedstorage.common.grid.screen.filter;

import java.util.function.BooleanSupplier;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;
import static net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED;

public class GridFilterButton extends AbstractWidget {
    private static final int SIZE = 12;
    private static final Identifier SPRITE = createIdentifier("grid/filter");
    private static final Identifier ACTIVE_SPRITE = createIdentifier("grid/filter_active");

    private final BooleanSupplier active;
    private final Runnable onPress;

    public GridFilterButton(final int x, final int y, final BooleanSupplier active, final Runnable onPress) {
        super(x, y, SIZE, SIZE, Component.empty());
        this.active = active;
        this.onPress = onPress;
    }

    @Override
    public void onClick(final MouseButtonEvent event, final boolean doubleClick) {
        onPress.run();
    }

    @Override
    protected void extractWidgetRenderState(final GuiGraphicsExtractor graphics,
                                            final int mouseX,
                                            final int mouseY,
                                            final float partialTicks) {
        graphics.blitSprite(GUI_TEXTURED, active.getAsBoolean() ? ACTIVE_SPRITE : SPRITE, getX(), getY(), SIZE, SIZE);
    }

    @Override
    protected void updateWidgetNarration(final NarrationElementOutput narrationElementOutput) {
        // no op
    }
}
