package com.refinedmods.refinedstorage.common.constructordestructor;

import com.refinedmods.refinedstorage.api.network.autocrafting.AutocraftingNetworkComponent;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.common.MinecraftIntegrationTest;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.autocrafting.autocrafter.AutocrafterBlockEntity;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

import static com.refinedmods.refinedstorage.common.GameTestUtil.MOD_BLOCKS;
import static com.refinedmods.refinedstorage.common.GameTestUtil.MOD_ITEMS;
import static com.refinedmods.refinedstorage.common.GameTestUtil.asResource;
import static com.refinedmods.refinedstorage.common.GameTestUtil.assertFluidPresent;
import static com.refinedmods.refinedstorage.common.GameTestUtil.assertItemEntityPresentExactly;
import static com.refinedmods.refinedstorage.common.GameTestUtil.createCraftingPattern;
import static com.refinedmods.refinedstorage.common.GameTestUtil.energyUsedPerTickExactly;
import static com.refinedmods.refinedstorage.common.GameTestUtil.insert;
import static com.refinedmods.refinedstorage.common.GameTestUtil.networkIsAvailable;
import static com.refinedmods.refinedstorage.common.GameTestUtil.prepareEnergyPlot;
import static com.refinedmods.refinedstorage.common.GameTestUtil.storageContainsExactly;
import static com.refinedmods.refinedstorage.common.constructordestructor.ConstructorTestPlots.preparePlot;
import static net.minecraft.world.item.Items.DIRT;
import static net.minecraft.world.item.Items.FIREWORK_ROCKET;
import static net.minecraft.world.item.Items.OAK_LOG;
import static net.minecraft.world.item.Items.OAK_PLANKS;
import static net.minecraft.world.item.Items.STICK;
import static net.minecraft.world.item.Items.STONE;
import static net.minecraft.world.level.material.Fluids.WATER;

public final class ConstructorTest {
    private ConstructorTest() {
    }

    @MinecraftIntegrationTest
    public static void shouldPlaceBlock(final GameTestHelper helper) {
        preparePlot(helper, Direction.EAST, (constructor, pos, sequence) -> {
            // Arrange
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network -> {
                insert(helper, network, DIRT, 10);
                insert(helper, network, STONE, 15);
            }));

            // Act
            constructor.setFilters(List.of(asResource(DIRT)));

            // Assert
            sequence
                .thenWaitUntil(() -> helper.assertBlockPresent(Blocks.DIRT, pos.east()))
                .thenWaitUntil(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 9),
                    new ResourceAmount(asResource(STONE), 15)
                ))
                .thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldPlaceWater(final GameTestHelper helper) {
        preparePlot(helper, Direction.EAST, (constructor, pos, sequence) -> {
            // Arrange
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network -> {
                insert(helper, network, DIRT, 10);
                insert(helper, network, STONE, 15);
                insert(helper, network, WATER, Platform.INSTANCE.getBucketAmount() * 2);
            }));

            // Act
            constructor.setFilters(List.of(asResource(WATER)));

            // Assert
            sequence
                .thenWaitUntil(() -> assertFluidPresent(helper, pos.east(), WATER, FluidState.AMOUNT_FULL))
                .thenWaitUntil(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 10),
                    new ResourceAmount(asResource(STONE), 15),
                    new ResourceAmount(asResource(WATER), Platform.INSTANCE.getBucketAmount())
                ))
                .thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldDropItem(final GameTestHelper helper) {
        preparePlot(helper, Direction.EAST, (constructor, pos, sequence) -> {
            // Arrange
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network -> {
                insert(helper, network, DIRT, 10);
                insert(helper, network, STONE, 15);
            }));

            // Act
            constructor.setDropItems(true);
            constructor.setFilters(List.of(asResource(DIRT)));

            // Assert
            sequence
                .thenWaitUntil(() -> helper.assertBlockNotPresent(Blocks.DIRT, pos.east()))
                .thenWaitUntil(() -> assertItemEntityPresentExactly(
                    helper,
                    DIRT.getDefaultInstance().copyWithCount(1),
                    pos.east(),
                    1
                ))
                .thenWaitUntil(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 9),
                    new ResourceAmount(asResource(STONE), 15)
                ))
                .thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldDropItemWithStackUpgrade(final GameTestHelper helper) {
        preparePlot(helper, Direction.EAST, (constructor, pos, sequence) -> {
            // Arrange
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network -> {
                insert(helper, network, DIRT, 65);
                insert(helper, network, STONE, 15);
            }));

            // Act
            constructor.setDropItems(true);
            constructor.setFilters(List.of(asResource(DIRT)));
            constructor.addUpgrade(MOD_ITEMS.getStackUpgrade().getDefaultInstance());

            // Assert
            sequence
                .thenIdle(20)
                .thenExecute(() -> helper.assertBlockNotPresent(Blocks.DIRT, pos.east()))
                .thenExecute(() -> assertItemEntityPresentExactly(
                    helper,
                    DIRT.getDefaultInstance().copyWithCount(64),
                    pos.east(),
                    1
                ))
                .thenExecute(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 1),
                    new ResourceAmount(asResource(STONE), 15)
                ))
                .thenIdle(20)
                .thenExecute(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(STONE), 15)
                ))
                .thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldPlaceFireworks(final GameTestHelper helper) {
        preparePlot(helper, Direction.EAST, (constructor, pos, sequence) -> {
            // Arrange
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network -> {
                insert(helper, network, DIRT, 10);
                insert(helper, network, FIREWORK_ROCKET, 15);
            }));

            // Act
            constructor.setFilters(List.of(asResource(FIREWORK_ROCKET)));

            // Assert
            sequence
                .thenWaitUntil(() -> helper.assertBlockPresent(Blocks.AIR, pos.east()))
                .thenWaitUntil(() -> helper.assertEntityPresent(EntityType.FIREWORK_ROCKET, pos.east()))
                .thenWaitUntil(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 10),
                    new ResourceAmount(asResource(FIREWORK_ROCKET), 14)
                ))
                .thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldUseNextFilterWhenPositionIsOccupied(final GameTestHelper helper) {
        preparePlot(helper, Direction.EAST, (constructor, pos, sequence) -> {
            // Arrange
            helper.setBlock(pos.east(), Blocks.STONE);
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network -> {
                insert(helper, network, DIRT, 10);
                insert(helper, network, FIREWORK_ROCKET, 15);
            }));

            // Act
            constructor.setFilters(List.of(asResource(DIRT), asResource(FIREWORK_ROCKET)));

            // Assert
            sequence
                .thenWaitUntil(() -> helper.assertEntityPresent(EntityType.FIREWORK_ROCKET, pos.east()))
                .thenWaitUntil(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(DIRT), 10),
                    new ResourceAmount(asResource(FIREWORK_ROCKET), 14)
                ))
                .thenExecute(() -> helper.assertBlockPresent(Blocks.STONE, pos.east()))
                .thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTick(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getConstructor().getDefault().rotated(Direction.EAST);
        prepareEnergyPlot(helper, state, AbstractConstructorBlockEntity.class, (_, pos, sequence) -> {
            // Assert
            final long expected = Platform.INSTANCE.getConfig().getConstructor().getEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTickWithSpeedUpgrade(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getConstructor().getDefault().rotated(Direction.EAST);
        prepareEnergyPlot(helper, state, AbstractConstructorBlockEntity.class, (blockEntity, pos, sequence) -> {
            // Act
            blockEntity.addUpgrade(MOD_ITEMS.getSpeedUpgrade().getDefaultInstance());

            // Assert
            final long expected = Platform.INSTANCE.getConfig().getConstructor().getEnergyUsage()
                + Platform.INSTANCE.getConfig().getUpgrade().getSpeedUpgradeEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTickWithMaximumSpeedUpgrades(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getConstructor().getDefault().rotated(Direction.EAST);
        prepareEnergyPlot(helper, state, AbstractConstructorBlockEntity.class, (blockEntity, pos, sequence) -> {
            // Act
            for (int i = 0; i < 4; ++i) {
                blockEntity.addUpgrade(MOD_ITEMS.getSpeedUpgrade().getDefaultInstance());
            }

            // Assert
            final long expected = Platform.INSTANCE.getConfig().getConstructor().getEnergyUsage()
                + 4 * Platform.INSTANCE.getConfig().getUpgrade().getSpeedUpgradeEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTickWithOtherUpgrades(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getConstructor().getDefault().rotated(Direction.EAST);
        prepareEnergyPlot(helper, state, AbstractConstructorBlockEntity.class, (blockEntity, pos, sequence) -> {
            // Act
            blockEntity.addUpgrade(MOD_ITEMS.getStackUpgrade().getDefaultInstance());
            blockEntity.addUpgrade(MOD_ITEMS.getAutocraftingUpgrade().getDefaultInstance());

            // Assert
            final long expected = Platform.INSTANCE.getConfig().getConstructor().getEnergyUsage()
                + Platform.INSTANCE.getConfig().getUpgrade().getStackUpgradeEnergyUsage()
                + Platform.INSTANCE.getConfig().getUpgrade().getAutocraftingUpgradeEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldPlaceBlockFromAutocraftingTask(final GameTestHelper helper) {
        preparePlot(helper, Direction.EAST, true, (constructor, pos, sequence) -> {
            // Arrange
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network -> {
                insert(helper, network, OAK_LOG, 1);
                insert(helper, network, STONE, 1);
            }));
            helper.getBlockEntity(pos.below().west(), AutocrafterBlockEntity.class).getPatternContainer().setItem(0,
                createCraftingPattern(List.of(OAK_LOG), List.of(0)));

            // Act
            constructor.setFilters(List.of(asResource(OAK_PLANKS)));
            constructor.addUpgrade(MOD_ITEMS.getAutocraftingUpgrade().getDefaultInstance());

            // Assert
            sequence
                .thenWaitUntil(() -> helper.assertBlockPresent(Blocks.OAK_PLANKS, pos.east()))
                .thenWaitUntil(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(OAK_PLANKS), 3),
                    new ResourceAmount(asResource(STONE), 1)
                ))
                .thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldNotUseOutputOfAutocraftingTaskWhenResourceIsNoLongerFiltered(
        final GameTestHelper helper
    ) {
        preparePlot(helper, Direction.EAST, true, (constructor, pos, sequence) -> {
            // Arrange
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network -> insert(helper, network, OAK_LOG, 1)));
            helper.getBlockEntity(pos.below().west(), AutocrafterBlockEntity.class).getPatternContainer().setItem(0,
                createCraftingPattern(List.of(OAK_LOG), List.of(0)));
            constructor.setFilters(List.of(asResource(OAK_PLANKS)));
            constructor.addUpgrade(MOD_ITEMS.getAutocraftingUpgrade().getDefaultInstance());
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network -> helper.assertFalse(
                network.getComponent(AutocraftingNetworkComponent.class).getStatuses().isEmpty(),
                "Expected an autocrafting task"
            )));

            // Act
            sequence.thenExecute(() -> constructor.setFilters(List.of()));

            // Assert
            sequence
                .thenWaitUntil(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(OAK_PLANKS), 4)
                ))
                .thenExecute(() -> helper.assertBlockPresent(Blocks.AIR, pos.east()))
                .thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldStartAutocraftingTaskPerConstructor(final GameTestHelper helper) {
        preparePlot(helper, Direction.EAST, true, (constructor, pos, sequence) -> {
            // Arrange
            final BlockPos otherPos = pos.below().south();
            helper.setBlock(otherPos, MOD_BLOCKS.getConstructor().getDefault().rotated(Direction.EAST));
            final AbstractConstructorBlockEntity otherConstructor =
                helper.getBlockEntity(otherPos, AbstractConstructorBlockEntity.class);
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network -> insert(helper, network, OAK_LOG, 2)));
            helper.getBlockEntity(pos.below().west(), AutocrafterBlockEntity.class).getPatternContainer().setItem(0,
                createCraftingPattern(List.of(OAK_LOG), List.of(0)));

            // Act
            constructor.setFilters(List.of(asResource(OAK_PLANKS)));
            constructor.addUpgrade(MOD_ITEMS.getAutocraftingUpgrade().getDefaultInstance());
            otherConstructor.setFilters(List.of(asResource(OAK_PLANKS)));
            otherConstructor.addUpgrade(MOD_ITEMS.getAutocraftingUpgrade().getDefaultInstance());

            // Assert
            sequence
                .thenWaitUntil(() -> helper.assertBlockPresent(Blocks.OAK_PLANKS, pos.east()))
                .thenWaitUntil(() -> helper.assertBlockPresent(Blocks.OAK_PLANKS, otherPos.east()))
                .thenWaitUntil(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(OAK_PLANKS), 6)
                ))
                .thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldNotAutocraftItemThatCannotBePlaced(final GameTestHelper helper) {
        preparePlot(helper, Direction.EAST, true, (constructor, pos, sequence) -> {
            // Arrange
            sequence.thenWaitUntil(networkIsAvailable(helper, pos, network -> insert(helper, network, OAK_PLANKS, 2)));
            helper.getBlockEntity(pos.below().west(), AutocrafterBlockEntity.class).getPatternContainer().setItem(0,
                createCraftingPattern(List.of(OAK_PLANKS, OAK_PLANKS), List.of(0, 3)));

            // Act
            constructor.setFilters(List.of(asResource(STICK)));
            constructor.addUpgrade(MOD_ITEMS.getAutocraftingUpgrade().getDefaultInstance());

            // Assert
            sequence
                .thenIdle(40)
                .thenExecute(() -> helper.assertBlockPresent(Blocks.AIR, pos.east()))
                .thenExecute(storageContainsExactly(
                    helper,
                    pos,
                    new ResourceAmount(asResource(OAK_PLANKS), 2)
                ))
                .thenSucceed();
        });
    }
}
