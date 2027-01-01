package com.refinedmods.refinedstorage.common.grid;

import com.refinedmods.refinedstorage.common.api.support.resource.ResourceContainer;
import com.refinedmods.refinedstorage.common.support.containermenu.ResourceSlot;
import com.refinedmods.refinedstorage.common.support.containermenu.ResourceSlotType;

import java.util.function.BooleanSupplier;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;

class GridFilterIconSlot extends ResourceSlot {
    private final BooleanSupplier active;

    GridFilterIconSlot(final ResourceContainer resourceContainer, final int x, final int y,
                       final BooleanSupplier active) {
        super(resourceContainer, 0, createTranslation("gui", "grid.save_filter.icon_help"), x, y,
            ResourceSlotType.FILTER);
        this.active = active;
    }

    @Override
    public boolean isActive() {
        return active.getAsBoolean();
    }
}
