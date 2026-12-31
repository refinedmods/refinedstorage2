package com.refinedmods.refinedstorage.common.api.constructordestructor;

import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;

import net.minecraft.world.entity.player.Player;
import org.apiguardian.api.API;

/**
 * What a constructor does with a resource in the world, such as placing a block or dropping an item.
 */
@API(status = API.Status.STABLE, since = "2.0.0-milestone.2.11")
public interface ConstructorStrategy {
    /**
     * @param resource the resource
     * @return the amount this strategy wants to use, or 0 if it does not handle the resource or has nothing to do
     *     right now
     */
    @API(status = API.Status.STABLE, since = "3.7.0")
    long getTransferQuota(ResourceKey resource);

    /**
     * @param resource the resource
     * @param amount   the amount available to use
     * @param actor    the actor
     * @param player   the player acting in the world
     * @return the amount used
     */
    @API(status = API.Status.STABLE, since = "3.7.0")
    long apply(ResourceKey resource, long amount, Actor actor, Player player);
}
