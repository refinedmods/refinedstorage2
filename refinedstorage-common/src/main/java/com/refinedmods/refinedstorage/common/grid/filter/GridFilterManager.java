package com.refinedmods.refinedstorage.common.grid.filter;

import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.jspecify.annotations.Nullable;

public class GridFilterManager {
    private final GridFilterRepository repository;
    private final List<GridFilter> filters = new ArrayList<>();
    private final List<GridFilter> filtersView = Collections.unmodifiableList(filters);
    private int activeIndex;

    public GridFilterManager(final GridFilterRepository repository) {
        this.repository = repository;
        final GridFilters loaded = repository.load();
        this.filters.addAll(loaded.filters());
        this.activeIndex = isValidIndex(loaded.activeIndex()) ? loaded.activeIndex() : GridFilters.NONE_ACTIVE;
    }

    public List<GridFilter> getAll() {
        return filtersView;
    }

    @Nullable
    public GridFilter getActive() {
        return hasActive() ? filters.get(activeIndex) : null;
    }

    public boolean hasActive() {
        return activeIndex != GridFilters.NONE_ACTIVE;
    }

    public boolean isActive(final int index) {
        return hasActive() && activeIndex == index;
    }

    public void addAndActivate(final String name, final String query, @Nullable final PlatformResourceKey icon) {
        filters.add(new GridFilter(name, query, icon));
        activeIndex = filters.size() - 1;
        save();
    }

    public void activate(final int index) {
        if (!isValidIndex(index)) {
            return;
        }
        activeIndex = index;
        save();
    }

    public void toggle(final int index) {
        if (isActive(index)) {
            clearActive();
        } else {
            activate(index);
        }
    }

    public void clearActive() {
        activeIndex = GridFilters.NONE_ACTIVE;
        save();
    }

    public void remove(final int index) {
        if (!isValidIndex(index)) {
            return;
        }
        filters.remove(index);
        if (activeIndex == index) {
            activeIndex = GridFilters.NONE_ACTIVE;
        } else if (activeIndex > index) {
            activeIndex--;
        }
        save();
    }

    public void move(final int from, final int to) {
        if (!isValidIndex(from) || !isValidIndex(to) || from == to) {
            return;
        }
        filters.add(to, filters.remove(from));
        activeIndex = getActiveIndexAfterMove(from, to);
        save();
    }

    private int getActiveIndexAfterMove(final int from, final int to) {
        final boolean movedActiveFilter = activeIndex == from;
        final boolean movedFilterFromAboveToBelowActive = from < activeIndex && activeIndex <= to;
        final boolean movedFilterFromBelowToAboveActive = to <= activeIndex && activeIndex < from;
        if (movedActiveFilter) {
            return to;
        }
        if (movedFilterFromAboveToBelowActive) {
            return activeIndex - 1;
        }
        if (movedFilterFromBelowToAboveActive) {
            return activeIndex + 1;
        }
        return activeIndex;
    }

    private boolean isValidIndex(final int index) {
        return index >= 0 && index < filters.size();
    }

    private void save() {
        repository.save(new GridFilters(List.copyOf(filters), activeIndex));
    }
}
