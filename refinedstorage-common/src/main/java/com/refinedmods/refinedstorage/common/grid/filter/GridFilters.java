package com.refinedmods.refinedstorage.common.grid.filter;

import java.util.List;

public record GridFilters(List<GridFilter> filters, int activeIndex) {
    public static final int NONE_ACTIVE = -1;
    public static final GridFilters EMPTY = new GridFilters(List.of(), NONE_ACTIVE);
}
