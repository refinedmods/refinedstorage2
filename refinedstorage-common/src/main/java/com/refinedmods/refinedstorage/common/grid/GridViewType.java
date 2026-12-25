package com.refinedmods.refinedstorage.common.grid;

public enum GridViewType {
    ALL,
    AUTOCRAFTABLE,
    NON_AUTOCRAFTABLE,
    STORED;

    boolean accepts(final boolean autocraftable, final long amount) {
        return switch (this) {
            case ALL -> true;
            case AUTOCRAFTABLE -> autocraftable;
            case NON_AUTOCRAFTABLE -> !autocraftable;
            case STORED -> amount > 0;
        };
    }
}
