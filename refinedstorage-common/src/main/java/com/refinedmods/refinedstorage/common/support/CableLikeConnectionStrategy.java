package com.refinedmods.refinedstorage.common.support;

import com.refinedmods.refinedstorage.common.api.support.network.ConnectionSink;
import com.refinedmods.refinedstorage.common.support.network.ColoredConnectionStrategy;

import java.util.function.Predicate;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import static com.refinedmods.refinedstorage.common.support.AbstractDirectionalBlock.tryExtractDirection;

class CableLikeConnectionStrategy extends ColoredConnectionStrategy {
    private final Predicate<Direction> connectionBlocked;

    CableLikeConnectionStrategy(final Supplier<BlockState> blockStateProvider,
                                final BlockPos origin,
                                final Predicate<Direction> connectionBlocked) {
        super(blockStateProvider, origin);
        this.connectionBlocked = connectionBlocked;
    }

    @Override
    public void addOutgoingConnections(final ConnectionSink sink) {
        final Direction myDirection = tryExtractDirection(blockStateProvider.get());
        for (final Direction direction : Direction.values()) {
            if (direction == myDirection || connectionBlocked.test(direction)) {
                continue;
            }
            sink.tryConnectInSameDimension(origin.relative(direction), direction.getOpposite());
        }
    }

    @Override
    public boolean canAcceptIncomingConnection(final Direction incomingDirection, final BlockState connectingState) {
        return !connectionBlocked.test(incomingDirection)
            && super.canAcceptIncomingConnection(incomingDirection, connectingState);
    }
}
