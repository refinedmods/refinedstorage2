package com.refinedmods.refinedstorage.common.support.containermenu;

import net.minecraft.world.inventory.Slot;

public class HiddenSlot extends Slot {
    public HiddenSlot(final Slot slot) {
        super(slot.container, slot.getContainerSlot(), slot.x, slot.y);
    }

    @Override
    public boolean isActive() {
        return false;
    }
}
