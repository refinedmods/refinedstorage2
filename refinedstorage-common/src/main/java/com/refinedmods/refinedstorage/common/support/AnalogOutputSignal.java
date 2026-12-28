package com.refinedmods.refinedstorage.common.support;

import java.util.function.LongSupplier;

import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public class AnalogOutputSignal {
    private static final int UNKNOWN = -1;
    private static final int MAX = 15;

    private final BlockEntity blockEntity;
    private final LongSupplier stored;
    private final LongSupplier capacity;

    private int lastSignal = UNKNOWN;

    public AnalogOutputSignal(final BlockEntity blockEntity, final LongSupplier stored, final LongSupplier capacity) {
        this.blockEntity = blockEntity;
        this.stored = stored;
        this.capacity = capacity;
    }

    public int get() {
        final long currentCapacity = capacity.getAsLong();
        if (currentCapacity <= 0) {
            return 0;
        }
        return Mth.lerpDiscrete((float) stored.getAsLong() / currentCapacity, 0, MAX);
    }

    public void updateIfNecessary() {
        final int signal = get();
        if (signal == lastSignal) {
            return;
        }
        final boolean isFirstUpdate = lastSignal == UNKNOWN;
        lastSignal = signal;
        final Level level = blockEntity.getLevel();
        if (!isFirstUpdate && level != null) {
            level.updateNeighbourForOutputSignal(blockEntity.getBlockPos(), blockEntity.getBlockState().getBlock());
        }
    }
}
