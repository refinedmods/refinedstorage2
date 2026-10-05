package com.refinedmods.refinedstorage.common.networking;

record NetworkNodeDetailsViewport(int x, int width, int top, int height) {
    int bottom() {
        return top + height;
    }

    boolean isVisible(final int y, final int elementHeight) {
        return y + elementHeight > top && y < bottom();
    }
}
