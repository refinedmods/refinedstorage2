package com.refinedmods.refinedstorage.common.support.tooltip;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.storage.TagValueInput;
import org.jspecify.annotations.Nullable;

public record ConfigurationTooltipComponent(CompoundTag tag,
                                            ConfigurationTooltipProvider provider,
                                            @Nullable Component helpText) implements TooltipComponent {
    public static Optional<TooltipComponent> create(final ItemStack stack,
                                                    final ConfigurationTooltipProvider provider,
                                                    @Nullable final Component helpText) {
        final TypedEntityData<BlockEntityType<?>> blockEntityData = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (blockEntityData == null) {
            return Optional.empty();
        }
        return Optional.of(new ConfigurationTooltipComponent(blockEntityData.copyTagWithoutId(), provider, helpText));
    }

    public List<ConfigurationTooltipLine> createLines(final HolderLookup.Provider registries) {
        final ConfigurationTooltipBuilder builder = new ConfigurationTooltipBuilder();
        provider.addToTooltip(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag), builder);
        return builder.build();
    }
}
