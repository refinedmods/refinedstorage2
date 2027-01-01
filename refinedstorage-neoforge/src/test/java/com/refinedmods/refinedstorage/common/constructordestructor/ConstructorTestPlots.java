package com.refinedmods.refinedstorage.common.constructordestructor;

import com.refinedmods.refinedstorage.common.storage.FluidStorageVariant;
import com.refinedmods.refinedstorage.common.storage.ItemStorageVariant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import org.apache.commons.lang3.function.TriConsumer;

import static com.refinedmods.refinedstorage.common.GameTestUtil.MOD_BLOCKS;
import static net.minecraft.core.BlockPos.ZERO;

final class ConstructorTestPlots {
    private ConstructorTestPlots() {
    }

    static void preparePlot(final GameTestHelper helper,
                            final Direction direction,
                            final TriConsumer<AbstractConstructorBlockEntity, BlockPos, GameTestSequence> consumer) {
        preparePlot(helper, direction, false, consumer);
    }

    static void preparePlot(final GameTestHelper helper,
                            final Direction direction,
                            final boolean addAutocrafter,
                            final TriConsumer<AbstractConstructorBlockEntity, BlockPos, GameTestSequence> consumer) {
        helper.setBlock(ZERO.above(), MOD_BLOCKS.getCreativeController().getDefault());
        if (addAutocrafter) {
            helper.setBlock(ZERO.above().above().west(), MOD_BLOCKS.getAutocrafter().getDefault());
        }
        helper.setBlock(ZERO.above().above(), MOD_BLOCKS.getItemStorageBlock(ItemStorageVariant.ONE_K));
        helper.setBlock(
            ZERO.above().above().north(),
            MOD_BLOCKS.getFluidStorageBlock(FluidStorageVariant.SIXTY_FOUR_B)
        );
        final BlockPos constructorPos = ZERO.above().above().above();
        helper.setBlock(constructorPos, MOD_BLOCKS.getConstructor().getDefault().rotated(direction));
        consumer.accept(
            helper.getBlockEntity(constructorPos, AbstractConstructorBlockEntity.class),
            constructorPos,
            helper.startSequence()
        );
    }
}
