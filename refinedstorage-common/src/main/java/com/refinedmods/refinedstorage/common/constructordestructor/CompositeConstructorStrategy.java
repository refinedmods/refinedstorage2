package com.refinedmods.refinedstorage.common.constructordestructor;

import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.common.api.constructordestructor.ConstructorStrategy;

import java.util.Collections;
import java.util.List;

import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

class CompositeConstructorStrategy implements ConstructorStrategy {
    private final List<ConstructorStrategy> strategies;

    CompositeConstructorStrategy(final List<ConstructorStrategy> strategies) {
        this.strategies = Collections.unmodifiableList(strategies);
    }

    @Override
    public long getTransferQuota(final ResourceKey resource) {
        for (final ConstructorStrategy strategy : strategies) {
            final long quota = strategy.getTransferQuota(resource);
            if (quota > 0) {
                return quota;
            }
        }
        return 0;
    }

    @Override
    public long apply(final ResourceKey resource, final long amount, final Actor actor, final Player player) {
        final ConstructorStrategy strategy = getStrategy(resource);
        return strategy == null ? 0 : strategy.apply(resource, amount, actor, player);
    }

    @Nullable
    private ConstructorStrategy getStrategy(final ResourceKey resource) {
        for (final ConstructorStrategy strategy : strategies) {
            if (strategy.getTransferQuota(resource) > 0) {
                return strategy;
            }
        }
        return null;
    }
}
