package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsViewport;
import com.refinedmods.refinedstorage.common.support.widget.SearchIconWidget;

import java.util.List;
import java.util.function.Function;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.PADDING;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;
import static net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED;

class NetworkNodeDetailsSearch<F extends EditBox> {
    private static final Identifier BACKGROUND = createIdentifier("network_monitor/storage_search");
    private static final int SEARCH_HEIGHT = 12;
    private static final int ICON_GAP = 2;
    private static final int BACKGROUND_OFFSET_X = PADDING + SearchIconWidget.SEARCH_SIZE + ICON_GAP;
    private static final int FIELD_OFFSET_Y = 2;
    private static final int FIELD_INSET_X = 2;
    private static final int FIELD_INSET_WIDTH = 6;

    static final int HEIGHT = SEARCH_HEIGHT + PADDING;

    private final Function<Integer, F> fieldFactory;
    private final Component help;
    @Nullable
    private F field;
    @Nullable
    private SearchIconWidget icon;

    NetworkNodeDetailsSearch(final Function<Integer, F> fieldFactory, final Component help) {
        this.fieldFactory = fieldFactory;
        this.help = help;
    }

    @Nullable
    F getField() {
        return field;
    }

    String getValue() {
        return field == null ? "" : field.getValue();
    }

    List<AbstractWidget> getWidgets(final int width) {
        if (field == null) {
            field = fieldFactory.apply(getBackgroundWidth(width) - FIELD_INSET_WIDTH);
        }
        if (icon == null) {
            icon = new SearchIconWidget(0, 0, () -> help, field);
        }
        return List.of(icon, field);
    }

    void position(final NetworkNodeDetailsViewport viewport, final int y) {
        if (field == null || icon == null) {
            return;
        }
        icon.setX(viewport.x() + PADDING);
        icon.setY(y);
        field.setX(viewport.x() + BACKGROUND_OFFSET_X + FIELD_INSET_X);
        field.setY(y + FIELD_OFFSET_Y);
        final boolean visible = isVisible(viewport, y);
        icon.visible = visible;
        field.visible = visible;
    }

    void renderBackground(final GuiGraphicsExtractor graphics, final NetworkNodeDetailsViewport viewport, final int y) {
        if (isVisible(viewport, y)) {
            graphics.blitSprite(GUI_TEXTURED, BACKGROUND, viewport.x() + BACKGROUND_OFFSET_X, y,
                getBackgroundWidth(viewport.width()), SEARCH_HEIGHT);
        }
    }

    private static boolean isVisible(final NetworkNodeDetailsViewport viewport, final int y) {
        return y >= viewport.top() - SEARCH_HEIGHT && y + SEARCH_HEIGHT <= viewport.bottom();
    }

    private static int getBackgroundWidth(final int width) {
        return width - PADDING - BACKGROUND_OFFSET_X;
    }
}
