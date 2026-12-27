package com.refinedmods.refinedstorage.common.support.tooltip;

import java.util.List;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.level.storage.TagValueInput;
import org.jspecify.annotations.Nullable;

public record ConfigurationTooltipComponent(CompoundTag tag,
                                            ConfigurationTooltipProvider provider,
                                            @Nullable Component helpText) implements TooltipComponent {
    public List<ConfigurationTooltipLine> createLines(final HolderLookup.Provider registries) {
        final ConfigurationTooltipBuilder builder = new ConfigurationTooltipBuilder();
        provider.addToTooltip(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag), builder);
        return builder.build();
    }
}
