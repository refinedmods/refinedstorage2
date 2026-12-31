package com.refinedmods.refinedstorage.common.constructordestructor;

import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.constructordestructor.ConstructorStrategy;
import com.refinedmods.refinedstorage.common.support.resource.FluidResource;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

public class PlaceFluidConstructorStrategy implements ConstructorStrategy {
    protected final ServerLevel level;
    protected final BlockPos pos;
    protected final Direction direction;

    public PlaceFluidConstructorStrategy(final ServerLevel level, final BlockPos pos, final Direction direction) {
        this.level = level;
        this.pos = pos;
        this.direction = direction;
    }

    @Override
    public long getTransferQuota(final ResourceKey resource) {
        if (!level.isLoaded(pos) || !(resource instanceof FluidResource)) {
            return 0;
        }
        return Platform.INSTANCE.getBucketAmount();
    }

    @Override
    public long apply(final ResourceKey resource, final long amount, final Actor actor, final Player player) {
        final long bucketAmount = Platform.INSTANCE.getBucketAmount();
        if (!(resource instanceof FluidResource fluidResource) || amount < bucketAmount) {
            return 0;
        }
        return Platform.INSTANCE.placeFluid(level, pos, direction, player, fluidResource) ? bucketAmount : 0;
    }
}
