package com.refinedmods.refinedstorage.common.support.tooltip;

import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.resource.filter.FilterMode;
import com.refinedmods.refinedstorage.api.storage.AccessMode;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceContainerContents;
import com.refinedmods.refinedstorage.common.support.RedstoneMode;
import com.refinedmods.refinedstorage.common.support.SchedulingModeType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;

public class ConfigurationTooltipBuilder {
    private static final Component FILTER = createConfigurationTranslation("filter");
    private static final Component FILTERS = createConfigurationTranslation("filters");
    private static final Component UPGRADES = createConfigurationTranslation("upgrades");

    private final List<ConfigurationTooltipLine> lines = new ArrayList<>();

    public ConfigurationTooltipBuilder text(final Component text) {
        lines.add(new ConfigurationTooltipLine.Text(text));
        return this;
    }

    public ConfigurationTooltipBuilder resources(final Component title, final List<ResourceKey> resources) {
        if (!resources.isEmpty()) {
            lines.add(new ConfigurationTooltipLine.Resources(title, resources));
        }
        return this;
    }

    public ConfigurationTooltipBuilder resourceAmounts(final Component title,
                                                       final ResourceContainerContents contents) {
        final List<ResourceAmount> resources = contents.slots().stream().flatMap(Optional::stream).toList();
        if (!resources.isEmpty()) {
            lines.add(new ConfigurationTooltipLine.ResourceAmounts(title, resources));
        }
        return this;
    }

    public ConfigurationTooltipBuilder items(final Component title, final List<ItemStack> items) {
        final List<ItemStack> nonEmptyItems = items.stream().filter(stack -> !stack.isEmpty()).toList();
        if (!nonEmptyItems.isEmpty()) {
            lines.add(new ConfigurationTooltipLine.Items(title, nonEmptyItems));
        }
        return this;
    }

    public ConfigurationTooltipBuilder redstoneMode(final RedstoneMode redstoneMode) {
        if (redstoneMode == RedstoneMode.IGNORE) {
            return this;
        }
        return text(createConfigurationTranslation("redstone_mode", createTranslation(
            "gui",
            redstoneMode == RedstoneMode.HIGH ? "redstone_mode.high" : "redstone_mode.low"
        )));
    }

    public ConfigurationTooltipBuilder filterMode(final FilterMode filterMode) {
        return text(createConfigurationTranslation("filter_mode", createTranslation(
            "gui",
            filterMode == FilterMode.ALLOW ? "filter_mode.allow" : "filter_mode.block"
        )));
    }

    public ConfigurationTooltipBuilder fuzzyMode(final boolean fuzzyMode) {
        if (!fuzzyMode) {
            return this;
        }
        return text(createConfigurationTranslation("fuzzy_mode", createTranslation("gui", "fuzzy_mode.on")));
    }

    public ConfigurationTooltipBuilder schedulingMode(final SchedulingModeType schedulingModeType) {
        if (schedulingModeType == SchedulingModeType.DEFAULT) {
            return this;
        }
        return text(createConfigurationTranslation("scheduling_mode", schedulingModeType.getName()));
    }

    public ConfigurationTooltipBuilder accessMode(final AccessMode accessMode) {
        return switch (accessMode) {
            case INSERT_EXTRACT -> this;
            case INSERT -> text(createConfigurationTranslation("access_mode",
                createTranslation("gui", "access_mode.insert")));
            case EXTRACT -> text(createConfigurationTranslation("access_mode",
                createTranslation("gui", "access_mode.extract")));
        };
    }

    public ConfigurationTooltipBuilder priority(final int insertPriority, final int extractPriority) {
        if (insertPriority == extractPriority) {
            return insertPriority == 0 ? this : text(createConfigurationTranslation("priority", insertPriority));
        }
        text(createConfigurationTranslation("insert_priority", insertPriority));
        return text(createConfigurationTranslation("extract_priority", extractPriority));
    }

    public ConfigurationTooltipBuilder voidExcess(final boolean voidExcess) {
        return voidExcess ? text(createConfigurationTranslation("void_excess")) : this;
    }

    public ConfigurationTooltipBuilder filters(final ResourceContainerContents filters) {
        return resources(filters.slots().size() == 1 ? FILTER : FILTERS, filters.slots().stream()
            .flatMap(Optional::stream)
            .map(ResourceAmount::resource)
            .toList());
    }

    public ConfigurationTooltipBuilder upgrades(final ItemContainerContents upgrades) {
        return items(UPGRADES, upgrades.allItemsCopyStream().toList());
    }

    public List<ConfigurationTooltipLine> build() {
        return List.copyOf(lines);
    }

    private static MutableComponent createConfigurationTranslation(final String name, final Object... args) {
        return createTranslation("misc", "configuration." + name, args);
    }
}
