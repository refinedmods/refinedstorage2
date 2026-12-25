package com.refinedmods.refinedstorage.common.grid;

import com.refinedmods.refinedstorage.common.support.Colors;

public enum AutocraftableResourceHint {
    AUTOCRAFTABLE,
    PATTERN_IN_INVENTORY;

    @Deprecated // used by the recipe integration mods
    public int getColor() {
        return this == AUTOCRAFTABLE ? Colors.gridSlotAutocraftable : Colors.gridSlotPatternInInventory;
    }
}
