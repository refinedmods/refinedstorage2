package com.refinedmods.refinedstorage.common.grid;

import com.refinedmods.refinedstorage.common.MinecraftIntegrationTest;
import com.refinedmods.refinedstorage.common.Platform;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.BlockState;

import static com.refinedmods.refinedstorage.common.GameTestUtil.MOD_BLOCKS;
import static com.refinedmods.refinedstorage.common.GameTestUtil.energyUsedPerTickExactly;
import static com.refinedmods.refinedstorage.common.GameTestUtil.prepareEnergyPlot;

public final class GridTest {
    private GridTest() {
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTick(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getGrid().getDefault().defaultBlockState();
        prepareEnergyPlot(helper, state, GridBlockEntity.class, (_, pos, sequence) -> {
            // Assert
            final long expected = Platform.INSTANCE.getConfig().getGrid().getEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTickForCraftingGrid(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getCraftingGrid().getDefault().defaultBlockState();
        prepareEnergyPlot(helper, state, CraftingGridBlockEntity.class, (_, pos, sequence) -> {
            // Assert
            final long expected = Platform.INSTANCE.getConfig().getCraftingGrid().getEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }
}
