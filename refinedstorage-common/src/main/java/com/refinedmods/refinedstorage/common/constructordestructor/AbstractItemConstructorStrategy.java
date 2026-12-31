package com.refinedmods.refinedstorage.common.constructordestructor;

import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.common.api.constructordestructor.ConstructorStrategy;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

abstract class AbstractItemConstructorStrategy implements ConstructorStrategy {
    protected final ServerLevel level;
    protected final BlockPos pos;
    protected final Direction direction;

    AbstractItemConstructorStrategy(final ServerLevel level, final BlockPos pos, final Direction direction) {
        this.level = level;
        this.pos = pos;
        this.direction = direction;
    }

    protected long getTransferAmount() {
        return 1;
    }

    @Override
    public final long getTransferQuota(final ResourceKey resource) {
        if (!level.isLoaded(pos) || !(resource instanceof ItemResource itemResource) || !accepts(itemResource)
            || !hasWork()) {
            return 0;
        }
        return getTransferAmount();
    }

    @Override
    public final long apply(final ResourceKey resource, final long amount, final Actor actor, final Player player) {
        if (!(resource instanceof ItemResource itemResource) || !accepts(itemResource)) {
            return 0;
        }
        return construct(itemResource.toItemStack(amount), actor, player) ? amount : 0;
    }

    protected abstract boolean accepts(ItemResource resource);

    protected abstract boolean construct(ItemStack itemStack, Actor actor, Player actingPlayer);

    protected abstract boolean hasWork();

    protected double getDispensePositionX() {
        return pos.getX() + 0.5D;
    }

    protected double getDispensePositionY() {
        return pos.getY() + (direction == Direction.DOWN ? 0.45D : 0.5D);
    }

    protected double getDispensePositionZ() {
        return pos.getZ() + 0.5D;
    }
}
