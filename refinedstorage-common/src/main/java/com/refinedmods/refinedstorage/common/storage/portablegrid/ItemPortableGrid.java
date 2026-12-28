package com.refinedmods.refinedstorage.common.storage.portablegrid;

import com.refinedmods.refinedstorage.api.network.energy.EnergyStorage;
import com.refinedmods.refinedstorage.common.api.support.slotreference.PlayerSlotReference;
import com.refinedmods.refinedstorage.common.storage.DiskInventory;

import net.minecraft.world.entity.player.Player;

class ItemPortableGrid extends AbstractPortableGrid {
    private final PlayerSlotReference playerSlotReference;

    ItemPortableGrid(final EnergyStorage energyStorage,
                     final DiskInventory diskInventory,
                     final PlayerSlotReference playerSlotReference) {
        super(energyStorage, diskInventory);
        this.playerSlotReference = playerSlotReference;
    }

    @Override
    public boolean canMenuStayOpen(final Player player) {
        return playerSlotReference.get(player).getItem() instanceof PortableGridBlockItem;
    }
}
