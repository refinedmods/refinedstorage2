package com.refinedmods.refinedstorage.common.autocrafting.autocraftermanager;

import com.refinedmods.refinedstorage.common.MinecraftIntegrationTest;
import com.refinedmods.refinedstorage.common.Platform;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.BlockState;

import static com.refinedmods.refinedstorage.common.GameTestUtil.MOD_BLOCKS;
import static com.refinedmods.refinedstorage.common.GameTestUtil.energyUsedPerTickExactly;
import static com.refinedmods.refinedstorage.common.GameTestUtil.prepareEnergyPlot;

public final class AutocrafterManagerTest {
    private AutocrafterManagerTest() {
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTick(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getAutocrafterManager().getDefault().defaultBlockState();
        prepareEnergyPlot(helper, state, AutocrafterManagerBlockEntity.class, (_, pos, sequence) -> {
            // Assert
            final long expected = Platform.INSTANCE.getConfig().getAutocrafterManager().getEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }
}
