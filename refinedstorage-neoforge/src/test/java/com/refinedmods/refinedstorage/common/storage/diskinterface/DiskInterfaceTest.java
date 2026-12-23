package com.refinedmods.refinedstorage.common.storage.diskinterface;

import com.refinedmods.refinedstorage.api.network.impl.node.storagetransfer.StorageTransferMode;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.filter.FilterMode;
import com.refinedmods.refinedstorage.common.MinecraftIntegrationTest;
import com.refinedmods.refinedstorage.common.Platform;

import java.util.Set;

import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import static com.refinedmods.refinedstorage.common.GameTestUtil.MOD_BLOCKS;
import static com.refinedmods.refinedstorage.common.GameTestUtil.MOD_ITEMS;
import static com.refinedmods.refinedstorage.common.GameTestUtil.asResource;
import static com.refinedmods.refinedstorage.common.GameTestUtil.createItemStorageDisk;
import static com.refinedmods.refinedstorage.common.GameTestUtil.energyUsedPerTickExactly;
import static com.refinedmods.refinedstorage.common.GameTestUtil.getItemAsDamaged;
import static com.refinedmods.refinedstorage.common.GameTestUtil.insert;
import static com.refinedmods.refinedstorage.common.GameTestUtil.networkIsAvailable;
import static com.refinedmods.refinedstorage.common.GameTestUtil.prepareEnergyPlot;
import static com.refinedmods.refinedstorage.common.GameTestUtil.storageContainsExactly;
import static com.refinedmods.refinedstorage.common.GameTestUtil.storageIsEmpty;
import static com.refinedmods.refinedstorage.common.storage.diskinterface.DiskInterfaceTestPlots.addDiskToDiskInterface;
import static com.refinedmods.refinedstorage.common.storage.diskinterface.DiskInterfaceTestPlots.isDiskInOutputWithAmount;
import static com.refinedmods.refinedstorage.common.storage.diskinterface.DiskInterfaceTestPlots.preparePlot;
import static net.minecraft.world.item.Items.DIAMOND_CHESTPLATE;
import static net.minecraft.world.item.Items.DIRT;

public final class DiskInterfaceTest {
    private DiskInterfaceTest() {
    }

    @MinecraftIntegrationTest
    public static void shouldInsertItemsIntoNetwork(final GameTestHelper helper) {
        preparePlot(helper, Direction.NORTH, (diskInterface, pos, sequence) -> {
            // Arrange
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network ->
                insert(helper, network, DIRT, 64)));

            // Act
            diskInterface.setTransferMode(StorageTransferMode.INSERT_INTO_NETWORK);

            // Assert
            sequence
                .thenWaitUntil(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 64)
                ))
                .thenExecute(() -> addDiskToDiskInterface(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 10)))
                .thenIdle(9 * 10)
                .thenExecute(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 74)
                ))
                .thenExecute(() -> isDiskInOutputWithAmount(helper, pos, 0))
                .thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldInsertItemsIntoNetworkWithStackUpgrade(final GameTestHelper helper) {
        preparePlot(helper, Direction.NORTH, (diskInterface, pos, sequence) -> {
            // Arrange
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network ->
                insert(helper, network, DIRT, 64)));

            // Act
            diskInterface.setTransferMode(StorageTransferMode.INSERT_INTO_NETWORK);
            diskInterface.addUpgrade(MOD_ITEMS.getStackUpgrade().getDefaultInstance());

            // Assert
            sequence
                .thenWaitUntil(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 64)
                ))
                .thenExecute(() -> addDiskToDiskInterface(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 64)))
                .thenIdle(9)
                .thenExecute(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 128)
                ))
                .thenExecute(() -> isDiskInOutputWithAmount(helper, pos, 0))
                .thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldInsertItemsIntoNetworkBlocklist(final GameTestHelper helper) {
        preparePlot(helper, Direction.NORTH, (diskInterface, pos, sequence) -> {
            // Arrange
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network ->
                insert(helper, network, DIRT, 64)));

            // Act
            final ItemStack damagedDiamondChestplate = getItemAsDamaged(DIAMOND_CHESTPLATE.getDefaultInstance(), 500);

            diskInterface.setTransferMode(StorageTransferMode.INSERT_INTO_NETWORK);
            diskInterface.setFuzzyMode(false);
            diskInterface.setFilters(Set.of(asResource(damagedDiamondChestplate)));
            diskInterface.setFilterMode(FilterMode.BLOCK);

            // Assert
            sequence
                .thenWaitUntil(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 64)
                ))
                .thenExecute(() -> addDiskToDiskInterface(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 5),
                    new ResourceAmount(asResource(damagedDiamondChestplate), 1)
                ))
                .thenIdle(9 * 6)
                .thenExecute(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 69)
                ))
                .thenExecute(() -> isDiskInOutputWithAmount(helper, pos, 1))
                .thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldInsertItemsIntoNetworkFuzzyBlocklist(final GameTestHelper helper) {
        preparePlot(helper, Direction.NORTH, (diskInterface, pos, sequence) -> {
            // Arrange
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network ->
                insert(helper, network, DIRT, 64)));

            // Act
            final ItemStack damagedDiamondChestplate = getItemAsDamaged(DIAMOND_CHESTPLATE.getDefaultInstance(), 500);

            diskInterface.setTransferMode(StorageTransferMode.INSERT_INTO_NETWORK);
            diskInterface.setFuzzyMode(true);
            diskInterface.setFilters(Set.of(asResource(DIAMOND_CHESTPLATE.getDefaultInstance())));
            diskInterface.setFilterMode(FilterMode.BLOCK);

            // Assert
            sequence
                .thenWaitUntil(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 64)
                ))
                .thenExecute(() -> addDiskToDiskInterface(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 5),
                    new ResourceAmount(asResource(damagedDiamondChestplate), 1),
                    new ResourceAmount(asResource(DIAMOND_CHESTPLATE.getDefaultInstance()), 1)
                ))
                .thenIdle(9 * 7)
                .thenExecute(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 69)
                ))
                .thenExecute(() -> isDiskInOutputWithAmount(helper, pos, 2))
                .thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldExtractItemsFromNetwork(final GameTestHelper helper) {
        preparePlot(helper, Direction.NORTH, (diskInterface, pos, sequence) -> {
            // Arrange
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network ->
                insert(helper, network, DIRT, 10)));

            // Act
            diskInterface.setTransferMode(StorageTransferMode.EXTRACT_FROM_NETWORK);

            // Assert
            sequence
                .thenWaitUntil(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 10)
                ))
                .thenExecute(() -> addDiskToDiskInterface(helper, pos))
                .thenIdle(9 * 10)
                .thenExecute(storageIsEmpty(helper, pos))
                .thenExecute(() -> isDiskInOutputWithAmount(helper, pos, 10))
                .thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldExtractItemsFromNetworkWithStackUpgrade(final GameTestHelper helper) {
        preparePlot(helper, Direction.NORTH, (diskInterface, pos, sequence) -> {
            // Arrange
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network ->
                insert(helper, network, DIRT, 64)));

            // Act
            diskInterface.setTransferMode(StorageTransferMode.EXTRACT_FROM_NETWORK);
            diskInterface.addUpgrade(MOD_ITEMS.getStackUpgrade().getDefaultInstance());

            // Assert
            sequence
                .thenWaitUntil(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 64)
                ))
                .thenExecute(() -> addDiskToDiskInterface(helper, pos))
                .thenIdle(9)
                .thenExecute(storageIsEmpty(helper, pos))
                .thenExecute(() -> isDiskInOutputWithAmount(helper, pos, 64))
                .thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldExtractItemsFromNetworkBlocklist(final GameTestHelper helper) {
        preparePlot(helper, Direction.NORTH, (diskInterface, pos, sequence) -> {
            final ItemStack damagedDiamondChestplate = getItemAsDamaged(DIAMOND_CHESTPLATE.getDefaultInstance(), 500);

            // Arrange
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network -> {
                insert(helper, network, DIRT, 5);
                insert(helper, network, asResource(damagedDiamondChestplate), 1);
            }));

            // Act
            diskInterface.setTransferMode(StorageTransferMode.EXTRACT_FROM_NETWORK);
            diskInterface.setFuzzyMode(false);
            diskInterface.setFilters(Set.of(asResource(damagedDiamondChestplate)));
            diskInterface.setFilterMode(FilterMode.BLOCK);

            // Assert
            sequence
                .thenWaitUntil(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 5),
                    new ResourceAmount(asResource(damagedDiamondChestplate), 1)
                ))
                .thenExecute(() -> addDiskToDiskInterface(helper, pos))
                .thenIdle(9 * 6)
                .thenExecute(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(damagedDiamondChestplate), 1)
                ))
                .thenExecute(() -> isDiskInOutputWithAmount(helper, pos, 5))
                .thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldExtractItemsFromNetworkFuzzyBlocklist(final GameTestHelper helper) {
        preparePlot(helper, Direction.NORTH, (diskInterface, pos, sequence) -> {
            final ItemStack damagedDiamondChestplate = getItemAsDamaged(DIAMOND_CHESTPLATE.getDefaultInstance(), 500);

            // Arrange
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network -> {
                insert(helper, network, DIRT, 5);
                insert(helper, network, asResource(damagedDiamondChestplate), 1);
                insert(helper, network, DIAMOND_CHESTPLATE, 1);
            }));

            // Act
            diskInterface.setTransferMode(StorageTransferMode.EXTRACT_FROM_NETWORK);
            diskInterface.setFuzzyMode(true);
            diskInterface.setFilters(Set.of(asResource(DIAMOND_CHESTPLATE.getDefaultInstance())));
            diskInterface.setFilterMode(FilterMode.BLOCK);

            // Assert
            sequence
                .thenWaitUntil(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 5),
                    new ResourceAmount(asResource(damagedDiamondChestplate), 1),
                    new ResourceAmount(asResource(DIAMOND_CHESTPLATE), 1)
                ))
                .thenExecute(() -> addDiskToDiskInterface(helper, pos))
                .thenIdle(9 * 7)
                .thenExecute(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(damagedDiamondChestplate), 1),
                    new ResourceAmount(asResource(DIAMOND_CHESTPLATE), 1)
                ))
                .thenExecute(() -> isDiskInOutputWithAmount(helper, pos, 5))
                .thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTick(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getDiskInterface().getDefault().defaultBlockState();
        prepareEnergyPlot(helper, state, AbstractDiskInterfaceBlockEntity.class, (_, pos, sequence) -> {
            // Assert
            final long expected = Platform.INSTANCE.getConfig().getDiskInterface().getEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTickWithSpeedUpgrade(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getDiskInterface().getDefault().defaultBlockState();
        prepareEnergyPlot(helper, state, AbstractDiskInterfaceBlockEntity.class, (blockEntity, pos, sequence) -> {
            // Act
            blockEntity.addUpgrade(MOD_ITEMS.getSpeedUpgrade().getDefaultInstance());

            // Assert
            final long expected = Platform.INSTANCE.getConfig().getDiskInterface().getEnergyUsage()
                + Platform.INSTANCE.getConfig().getUpgrade().getSpeedUpgradeEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTickWithMaximumSpeedUpgrades(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getDiskInterface().getDefault().defaultBlockState();
        prepareEnergyPlot(helper, state, AbstractDiskInterfaceBlockEntity.class, (blockEntity, pos, sequence) -> {
            // Act
            for (int i = 0; i < 4; ++i) {
                blockEntity.addUpgrade(MOD_ITEMS.getSpeedUpgrade().getDefaultInstance());
            }

            // Assert
            final long expected = Platform.INSTANCE.getConfig().getDiskInterface().getEnergyUsage()
                + 4 * Platform.INSTANCE.getConfig().getUpgrade().getSpeedUpgradeEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTickWithStackUpgrade(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getDiskInterface().getDefault().defaultBlockState();
        prepareEnergyPlot(helper, state, AbstractDiskInterfaceBlockEntity.class, (blockEntity, pos, sequence) -> {
            // Act
            blockEntity.addUpgrade(MOD_ITEMS.getStackUpgrade().getDefaultInstance());

            // Assert
            final long expected = Platform.INSTANCE.getConfig().getDiskInterface().getEnergyUsage()
                + Platform.INSTANCE.getConfig().getUpgrade().getStackUpgradeEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTickWithDisks(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getDiskInterface().getDefault().defaultBlockState();
        prepareEnergyPlot(helper, state, AbstractDiskInterfaceBlockEntity.class, (blockEntity, pos, sequence) -> {
            // Act
            blockEntity.getDiskInventory().setItem(0, createItemStorageDisk(helper));
            blockEntity.getDiskInventory().setItem(1, createItemStorageDisk(helper));
            blockEntity.getDiskInventory().setChanged();

            // Assert
            final long expected = Platform.INSTANCE.getConfig().getDiskInterface().getEnergyUsage()
                + 2 * Platform.INSTANCE.getConfig().getDiskInterface().getEnergyUsagePerDisk();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }
}
