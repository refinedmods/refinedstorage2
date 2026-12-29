package com.refinedmods.refinedstorage.common.storage.portablegrid;

import com.refinedmods.refinedstorage.api.network.energy.EnergyStorage;
import com.refinedmods.refinedstorage.common.api.support.slotreference.SlotReference;
import com.refinedmods.refinedstorage.common.storage.DiskInventory;

import net.minecraft.world.entity.player.Player;

class ItemPortableGrid extends AbstractPortableGrid {
    private final SlotReference slotReference;

    ItemPortableGrid(final EnergyStorage energyStorage,
                     final DiskInventory diskInventory,
                     final SlotReference slotReference) {
        super(energyStorage, diskInventory, () -> {
        });
        this.slotReference = slotReference;
    }

    @Override
    public boolean canMenuStayOpen(final Player player) {
        return slotReference.resolve(player)
            .map(stack -> stack.getItem() instanceof PortableGridBlockItem)
            .orElse(false);
    }
}
