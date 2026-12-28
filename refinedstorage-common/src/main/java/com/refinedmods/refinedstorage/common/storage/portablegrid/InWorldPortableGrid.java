package com.refinedmods.refinedstorage.common.storage.portablegrid;

import com.refinedmods.refinedstorage.api.network.energy.EnergyStorage;
import com.refinedmods.refinedstorage.api.storage.StateTrackedStorage;
import com.refinedmods.refinedstorage.common.api.grid.GridStatus;
import com.refinedmods.refinedstorage.common.storage.DiskInventory;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

class InWorldPortableGrid extends AbstractPortableGrid {
    private final AbstractPortableGridBlockEntity blockEntity;

    InWorldPortableGrid(final EnergyStorage energyStorage,
                        final DiskInventory diskInventory,
                        final StateTrackedStorage.Listener diskListener,
                        final AbstractPortableGridBlockEntity blockEntity) {
        super(energyStorage, diskInventory, diskListener);
        this.blockEntity = blockEntity;
    }

    @Override
    public boolean canMenuStayOpen(final Player player) {
        return Container.stillValidBlockEntity(blockEntity, player);
    }

    @Override
    public GridStatus getStatus() {
        final GridStatus status = super.getStatus();
        if (status != GridStatus.ACTIVE) {
            return status;
        }
        final Level level = blockEntity.getLevel();
        final BlockPos worldPosition = blockEntity.getBlockPos();
        final boolean redstoneModeActive = level != null
            && blockEntity.getRedstoneMode().isActive(level.hasNeighborSignal(worldPosition));
        return redstoneModeActive ? GridStatus.ACTIVE : GridStatus.INACTIVE;
    }
}
