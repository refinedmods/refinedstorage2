package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.common.MinecraftIntegrationTest;
import com.refinedmods.refinedstorage.common.Platform;

import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.BlockState;

import static com.refinedmods.refinedstorage.common.GameTestUtil.MOD_BLOCKS;
import static com.refinedmods.refinedstorage.common.GameTestUtil.MOD_ITEMS;
import static com.refinedmods.refinedstorage.common.GameTestUtil.energyUsedPerTickExactly;
import static com.refinedmods.refinedstorage.common.GameTestUtil.prepareEnergyPlot;

public final class WirelessTransmitterTest {
    private WirelessTransmitterTest() {
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTick(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getWirelessTransmitter().getDefault().rotated(Direction.DOWN);
        prepareEnergyPlot(helper, state, WirelessTransmitterBlockEntity.class, (_, pos, sequence) -> {
            // Assert
            final long expected = Platform.INSTANCE.getConfig().getWirelessTransmitter().getEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTickWithRangeUpgrade(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getWirelessTransmitter().getDefault().rotated(Direction.DOWN);
        prepareEnergyPlot(helper, state, WirelessTransmitterBlockEntity.class, (blockEntity, pos, sequence) -> {
            // Act
            blockEntity.addUpgrade(MOD_ITEMS.getRangeUpgrade().getDefaultInstance());

            // Assert
            final long expected = Platform.INSTANCE.getConfig().getWirelessTransmitter().getEnergyUsage()
                + Platform.INSTANCE.getConfig().getUpgrade().getRangeUpgradeEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTickWithMaximumRangeUpgrades(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getWirelessTransmitter().getDefault().rotated(Direction.DOWN);
        prepareEnergyPlot(helper, state, WirelessTransmitterBlockEntity.class, (blockEntity, pos, sequence) -> {
            // Act
            for (int i = 0; i < 4; ++i) {
                blockEntity.addUpgrade(MOD_ITEMS.getRangeUpgrade().getDefaultInstance());
            }

            // Assert
            final long expected = Platform.INSTANCE.getConfig().getWirelessTransmitter().getEnergyUsage()
                + 4 * Platform.INSTANCE.getConfig().getUpgrade().getRangeUpgradeEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 10, expected);
            sequence.thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTickWithCreativeRangeUpgrade(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getWirelessTransmitter().getDefault().rotated(Direction.DOWN);
        prepareEnergyPlot(helper, state, WirelessTransmitterBlockEntity.class, (blockEntity, pos, sequence) -> {
            // Act
            blockEntity.addUpgrade(MOD_ITEMS.getCreativeRangeUpgrade().getDefaultInstance());

            // Assert
            final long expected = Platform.INSTANCE.getConfig().getWirelessTransmitter().getEnergyUsage()
                + Platform.INSTANCE.getConfig().getUpgrade().getCreativeRangeUpgradeEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }
}
