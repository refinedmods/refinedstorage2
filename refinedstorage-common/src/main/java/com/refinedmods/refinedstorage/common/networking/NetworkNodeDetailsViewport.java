package com.refinedmods.refinedstorage.common.networking;

record NetworkNodeDetailsViewport(int x, int width, int top, int height) {
    int bottom() {
        return top + height;
    }

    NetworkNodeDetailsViewport indent(final int amount) {
        if (amount == 0) {
            return this;
        }
        return new NetworkNodeDetailsViewport(x + amount, width - amount, top, height);
    }

    boolean isVisible(final int y, final int elementHeight) {
        return y + elementHeight > top && y < bottom();
    }
}
