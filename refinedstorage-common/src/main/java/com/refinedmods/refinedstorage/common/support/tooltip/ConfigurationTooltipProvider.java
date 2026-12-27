package com.refinedmods.refinedstorage.common.support.tooltip;

import net.minecraft.world.level.storage.ValueInput;

@FunctionalInterface
public interface ConfigurationTooltipProvider {
    void addToTooltip(ValueInput input, ConfigurationTooltipBuilder builder);
}
