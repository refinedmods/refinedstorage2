package com.refinedmods.refinedstorage.common.support.widget;

import net.minecraft.client.gui.components.WidgetSprites;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;

public final class ExpandCollapseSprites {
    public static final WidgetSprites EXPAND = new WidgetSprites(
        createIdentifier("widget/expand"),
        createIdentifier("widget/expand_disabled"),
        createIdentifier("widget/expand_focused"),
        createIdentifier("widget/expand_disabled")
    );
    public static final WidgetSprites COLLAPSE = new WidgetSprites(
        createIdentifier("widget/collapse"),
        createIdentifier("widget/collapse_focused")
    );

    private ExpandCollapseSprites() {
    }
}
