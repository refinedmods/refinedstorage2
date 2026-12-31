package com.refinedmods.refinedstorage.common.grid.filter;

public interface GridFilterRepository {
    void save(GridFilters filters);

    GridFilters load();
}
