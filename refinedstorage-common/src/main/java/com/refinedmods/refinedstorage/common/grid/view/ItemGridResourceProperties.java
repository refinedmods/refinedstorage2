package com.refinedmods.refinedstorage.common.grid.view;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

final class ItemGridResourceProperties {
    static final String ENCHANTED = "enchanted";
    static final String DAMAGED = "damaged";

    private ItemGridResourceProperties() {
    }

    static Set<String> of(final ItemStack itemStack) {
        final Set<String> properties = new HashSet<>();
        if (EnchantmentHelper.hasAnyEnchantments(itemStack)) {
            properties.add(ENCHANTED);
        }
        if (itemStack.isDamaged()) {
            properties.add(DAMAGED);
        }
        return properties;
    }
}
