package com.refinedmods.refinedstorage.common.grid.view;

import com.refinedmods.refinedstorage.common.MinecraftRegistriesTest;

import java.util.Set;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@MinecraftRegistriesTest
class ItemGridResourcePropertiesTest {
    @Test
    void shouldHaveNoPropertiesForPlainItem() {
        // Arrange
        final ItemStack itemStack = new ItemStack(Items.DIRT);

        // Act
        final Set<String> properties = ItemGridResourceProperties.of(itemStack);

        // Assert
        assertThat(properties).isEmpty();
    }

    @Test
    void shouldBeEnchantedWhenItemHasEnchantments() {
        // Arrange
        final ItemStack itemStack = new ItemStack(Items.DIAMOND_SWORD);
        itemStack.set(DataComponents.ENCHANTMENTS, createEnchantments());

        // Act
        final Set<String> properties = ItemGridResourceProperties.of(itemStack);

        // Assert
        assertThat(properties).containsExactly(ItemGridResourceProperties.ENCHANTED);
    }

    @Test
    void shouldBeEnchantedWhenItemStoresEnchantments() {
        // Arrange
        final ItemStack itemStack = new ItemStack(Items.ENCHANTED_BOOK);
        itemStack.set(DataComponents.STORED_ENCHANTMENTS, createEnchantments());

        // Act
        final Set<String> properties = ItemGridResourceProperties.of(itemStack);

        // Assert
        assertThat(properties).containsExactly(ItemGridResourceProperties.ENCHANTED);
    }

    @Test
    void shouldBeDamagedWhenItemHasLostDurability() {
        // Arrange
        final ItemStack itemStack = createDamageableItem(10);

        // Act
        final Set<String> properties = ItemGridResourceProperties.of(itemStack);

        // Assert
        assertThat(properties).containsExactly(ItemGridResourceProperties.DAMAGED);
    }

    @Test
    void shouldNotBeDamagedWhenItemHasFullDurability() {
        // Arrange
        final ItemStack itemStack = createDamageableItem(0);

        // Act
        final Set<String> properties = ItemGridResourceProperties.of(itemStack);

        // Assert
        assertThat(properties).isEmpty();
    }

    @Test
    void shouldBeEnchantedAndDamaged() {
        // Arrange
        final ItemStack itemStack = createDamageableItem(10);
        itemStack.set(DataComponents.ENCHANTMENTS, createEnchantments());

        // Act
        final Set<String> properties = ItemGridResourceProperties.of(itemStack);

        // Assert
        assertThat(properties).containsExactlyInAnyOrder(
            ItemGridResourceProperties.ENCHANTED,
            ItemGridResourceProperties.DAMAGED
        );
    }

    private static ItemStack createDamageableItem(final int damage) {
        final ItemStack itemStack = new ItemStack(Items.DIAMOND_SWORD);
        itemStack.set(DataComponents.MAX_DAMAGE, 100);
        itemStack.set(DataComponents.DAMAGE, damage);
        return itemStack;
    }

    private static ItemEnchantments createEnchantments() {
        final Enchantment enchantment = Enchantment.enchantment(Enchantment.definition(
            HolderSet.empty(),
            1,
            1,
            Enchantment.constantCost(1),
            Enchantment.constantCost(1),
            1
        )).build(Identifier.withDefaultNamespace("test"));
        final ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        enchantments.set(Holder.direct(enchantment), 1);
        return enchantments.toImmutable();
    }
}
