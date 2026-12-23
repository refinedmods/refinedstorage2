package com.refinedmods.refinedstorage.common.security;

import com.refinedmods.refinedstorage.common.MinecraftIntegrationTest;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.content.DataComponents;

import java.util.UUID;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import static com.refinedmods.refinedstorage.common.GameTestUtil.MOD_BLOCKS;
import static com.refinedmods.refinedstorage.common.GameTestUtil.MOD_ITEMS;
import static com.refinedmods.refinedstorage.common.GameTestUtil.energyUsedPerTickExactly;
import static com.refinedmods.refinedstorage.common.GameTestUtil.prepareEnergyPlot;

public final class SecurityManagerTest {
    private SecurityManagerTest() {
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTick(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getSecurityManager().getDefault().defaultBlockState();
        prepareEnergyPlot(helper, state, SecurityManagerBlockEntity.class, (_, pos, sequence) -> {
            // Assert
            final long expected = Platform.INSTANCE.getConfig().getSecurityManager().getEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTickWithSecurityCards(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getSecurityManager().getDefault().defaultBlockState();
        prepareEnergyPlot(helper, state, SecurityManagerBlockEntity.class, (blockEntity, pos, sequence) -> {
            // Act
            blockEntity.getSecurityCards().setItem(0, createBoundSecurityCard());
            blockEntity.getSecurityCards().setItem(1, createBoundSecurityCard());
            blockEntity.getSecurityCards().setChanged();

            // Assert
            final long expected = Platform.INSTANCE.getConfig().getSecurityManager().getEnergyUsage()
                + 2 * Platform.INSTANCE.getConfig().getSecurityCard().getEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTickWithFallbackSecurityCard(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getSecurityManager().getDefault().defaultBlockState();
        prepareEnergyPlot(helper, state, SecurityManagerBlockEntity.class, (blockEntity, pos, sequence) -> {
            // Act
            blockEntity.getFallbackSecurityCard()
                .setItem(0, MOD_ITEMS.getFallbackSecurityCard().getDefaultInstance());
            blockEntity.getFallbackSecurityCard().setChanged();

            // Assert
            final long expected = Platform.INSTANCE.getConfig().getSecurityManager().getEnergyUsage()
                + Platform.INSTANCE.getConfig().getFallbackSecurityCard().getEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }

    @MinecraftIntegrationTest
    public static void shouldUseEnergyEveryTickWithSecurityCardsAndFallbackSecurityCard(final GameTestHelper helper) {
        final BlockState state = MOD_BLOCKS.getSecurityManager().getDefault().defaultBlockState();
        prepareEnergyPlot(helper, state, SecurityManagerBlockEntity.class, (blockEntity, pos, sequence) -> {
            // Act
            blockEntity.getSecurityCards().setItem(0, createBoundSecurityCard());
            blockEntity.getSecurityCards().setItem(1, createBoundSecurityCard());
            blockEntity.getSecurityCards().setChanged();
            blockEntity.getFallbackSecurityCard()
                .setItem(0, MOD_ITEMS.getFallbackSecurityCard().getDefaultInstance());
            blockEntity.getFallbackSecurityCard().setChanged();

            // Assert
            final long expected = Platform.INSTANCE.getConfig().getSecurityManager().getEnergyUsage()
                + 2 * Platform.INSTANCE.getConfig().getSecurityCard().getEnergyUsage()
                + Platform.INSTANCE.getConfig().getFallbackSecurityCard().getEnergyUsage();
            energyUsedPerTickExactly(helper, sequence, pos, 20, expected);
            sequence.thenSucceed();
        });
    }

    private static ItemStack createBoundSecurityCard() {
        final ItemStack card = MOD_ITEMS.getSecurityCard().getDefaultInstance();
        card.set(
            DataComponents.INSTANCE.getSecurityCardBoundPlayer(),
            new SecurityCardBoundPlayer(UUID.randomUUID(), "Player")
        );
        return card;
    }
}
