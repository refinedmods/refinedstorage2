package com.refinedmods.refinedstorage.common.constructordestructor;

import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.ItemStack;

public class PlaceFireworksConstructorStrategy extends AbstractItemConstructorStrategy {
    public PlaceFireworksConstructorStrategy(
        final ServerLevel level,
        final BlockPos pos,
        final Direction direction
    ) {
        super(level, pos, direction);
    }

    @Override
    protected boolean accepts(final ItemResource resource) {
        return resource.item() instanceof FireworkRocketItem;
    }

    @Override
    protected boolean construct(final ItemStack itemStack, final Actor actor, final Player actingPlayer) {
        level.addFreshEntity(new FireworkRocketEntity(
            level,
            getDispensePositionX(),
            getDispensePositionY(),
            getDispensePositionZ(),
            itemStack
        ));
        return true;
    }

    @Override
    protected boolean hasWork() {
        return true;
    }
}
