package com.refinedmods.refinedstorage.common.support.tooltip;

import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public sealed interface ConfigurationTooltipLine {
    record Text(Component text) implements ConfigurationTooltipLine {
    }

    record Resources(Component title, List<ResourceKey> resources) implements ConfigurationTooltipLine {
        public Resources {
            resources = List.copyOf(resources);
        }
    }

    record ResourceAmounts(Component title, List<ResourceAmount> resources) implements ConfigurationTooltipLine {
        public ResourceAmounts {
            resources = List.copyOf(resources);
        }
    }

    record Items(Component title, List<ItemStack> items) implements ConfigurationTooltipLine {
        public Items {
            items = items.stream().map(ItemStack::copy).toList();
        }
    }
}
