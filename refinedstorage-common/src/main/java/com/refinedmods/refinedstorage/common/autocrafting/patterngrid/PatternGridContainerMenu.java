package com.refinedmods.refinedstorage.common.autocrafting.patterngrid;

import com.refinedmods.refinedstorage.common.content.Menus;
import com.refinedmods.refinedstorage.common.support.RedstoneMode;
import com.refinedmods.refinedstorage.common.support.containermenu.ClientProperty;
import com.refinedmods.refinedstorage.common.support.containermenu.PropertyTypes;
import com.refinedmods.refinedstorage.common.support.containermenu.ServerProperty;

import net.minecraft.world.entity.player.Inventory;

public class PatternGridContainerMenu extends AbstractPatternGridContainerMenu {
    public PatternGridContainerMenu(final int syncId,
                                    final Inventory playerInventory,
                                    final PatternGridData patternGridData) {
        super(Menus.INSTANCE.getPatternGrid(), syncId, playerInventory, patternGridData);
        registerProperty(new ClientProperty<>(PropertyTypes.REDSTONE_MODE, RedstoneMode.IGNORE));
        resized(0, 0, 0);
    }

    PatternGridContainerMenu(final int syncId,
                             final Inventory playerInventory,
                             final PatternGridBlockEntity patternGrid) {
        super(Menus.INSTANCE.getPatternGrid(), syncId, playerInventory, patternGrid);
        registerProperty(new ServerProperty<>(
            PropertyTypes.REDSTONE_MODE,
            patternGrid::getRedstoneMode,
            patternGrid::setRedstoneMode
        ));
        resized(0, 0, 0);
    }
}
