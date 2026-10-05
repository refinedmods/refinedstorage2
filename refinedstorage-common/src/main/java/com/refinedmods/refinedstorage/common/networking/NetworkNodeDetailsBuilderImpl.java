package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.impl.node.AbstractNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.impl.node.MergedStorageContentsNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.impl.node.StorageConfigurationDetails;
import com.refinedmods.refinedstorage.api.network.impl.node.StorageContentsNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.resource.filter.FilterMode;
import com.refinedmods.refinedstorage.api.storage.AccessMode;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsBuilder;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceContainer;
import com.refinedmods.refinedstorage.common.support.FilterWithFuzzyMode;
import com.refinedmods.refinedstorage.common.support.SchedulingModeType;
import com.refinedmods.refinedstorage.common.upgrade.UpgradeContainer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.NO;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.YES;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;

public class NetworkNodeDetailsBuilderImpl implements NetworkNodeDetailsBuilder {
    private static final Component UPGRADES = createTranslation("gui", "network_monitor.details.upgrades");

    private final List<NetworkNodeDetailsElement> elements = new ArrayList<>();

    @Override
    public NetworkNodeDetailsBuilderImpl text(final Component text) {
        elements.add(new NetworkNodeDetailsElement.Text(text));
        return this;
    }

    @Override
    public NetworkNodeDetailsBuilderImpl text(final Component text, final Component rightText) {
        elements.add(new NetworkNodeDetailsElement.Text(text, rightText));
        return this;
    }

    public NetworkNodeDetailsBuilderImpl property(final String name, final Object... args) {
        return text(createDetailsTranslation(name, args));
    }

    public NetworkNodeDetailsBuilderImpl property(final String name, final boolean value) {
        return text(createDetailsTranslation(name, value ? YES : NO));
    }

    @Override
    public NetworkNodeDetailsBuilderImpl resources(final List<Optional<ResourceKey>> resources) {
        elements.add(new NetworkNodeDetailsElement.Resources(resources));
        return this;
    }

    @Override
    public NetworkNodeDetailsBuilderImpl resourceAmounts(final List<Optional<ResourceAmount>> resources) {
        elements.add(new NetworkNodeDetailsElement.ResourceAmounts(resources));
        return this;
    }

    @Override
    public NetworkNodeDetailsBuilderImpl progress(final long stored, final long capacity) {
        elements.add(new NetworkNodeDetailsElement.Progress(stored, capacity, true));
        return this;
    }

    public NetworkNodeDetailsBuilderImpl storage(final StorageContentsNetworkNodeDetails details,
                                                 final FilterWithFuzzyMode filter) {
        elements.add(new NetworkNodeDetailsElement.Progress(
            details.getStored(),
            details.getCapacity(),
            details.hasCapacity()
        ));
        storageConfiguration(details.getConfiguration(), filter);
        elements.add(new NetworkNodeDetailsElement.StorageContents(details.getContents()));
        return this;
    }

    public NetworkNodeDetailsBuilderImpl storage(final MergedStorageContentsNetworkNodeDetails merged) {
        elements.add(new NetworkNodeDetailsElement.Progress(
            merged.getStored(),
            merged.getCapacity(),
            merged.hasCapacity()
        ));
        elements.add(new NetworkNodeDetailsElement.StorageContents(List.copyOf(merged.getContents().copyState())));
        return this;
    }

    private void storageConfiguration(final StorageConfigurationDetails configuration,
                                      final FilterWithFuzzyMode filter) {
        filters(configuration.filterMode(), filter);
        property("access_mode", createAccessModeText(configuration.accessMode()));
        if (configuration.insertPriority() == configuration.extractPriority()) {
            property("priority", configuration.insertPriority());
        } else {
            property("insert_priority", configuration.insertPriority());
            property("extract_priority", configuration.extractPriority());
        }
        if (configuration.voidExcess()) {
            property("void_excess");
        }
    }

    @Override
    public NetworkNodeDetailsBuilderImpl items(final Component title, final List<ItemStack> items) {
        text(title);
        elements.add(new NetworkNodeDetailsElement.Items(items));
        return this;
    }

    @Override
    public NetworkNodeDetailsBuilderImpl patterns(final Component title, final List<ItemStack> patterns) {
        text(title);
        elements.add(new NetworkNodeDetailsElement.Patterns(patterns));
        return this;
    }

    public NetworkNodeDetailsBuilderImpl filters(@Nullable final FilterMode filterMode,
                                                 final FilterWithFuzzyMode filter) {
        return filters(filterMode, filter.isFuzzyMode(), filter.getFilterContainer());
    }

    @Override
    public NetworkNodeDetailsBuilderImpl filters(@Nullable final FilterMode filterMode,
                                                 final boolean fuzzyMode,
                                                 final ResourceContainer filters) {
        final Component fuzzyModeText = createFuzzyModeText(fuzzyMode);
        if (filterMode != null) {
            text(createDetailsTranslation("filter_mode", createFilterModeText(filterMode)), fuzzyModeText);
        } else {
            text(fuzzyModeText);
        }
        final List<Optional<ResourceKey>> resources = getResources(filters);
        final boolean hasFilters = resources.stream().anyMatch(Optional::isPresent);
        if (filterMode != FilterMode.BLOCK || hasFilters) {
            resources(resources);
        }
        return this;
    }

    public NetworkNodeDetailsBuilderImpl schedulingMode(final SchedulingModeType schedulingModeType) {
        return property("scheduling_mode", schedulingModeType.getName());
    }

    public NetworkNodeDetailsBuilderImpl upgrades(final UpgradeContainer upgradeContainer) {
        return upgrades(upgradeContainer.getItems());
    }

    @Override
    public NetworkNodeDetailsBuilderImpl upgrades(final List<ItemStack> upgrades) {
        return items(UPGRADES, upgrades);
    }

    public List<NetworkNodeDetailsElement> getElements() {
        return elements;
    }

    @Override
    public NetworkNodeDetails build(final NetworkNodeDetails details) {
        if (!(details instanceof AbstractNetworkNodeDetails baseDetails)) {
            return details;
        }
        return new PlatformNetworkNodeDetails(baseDetails.getEnergyUsage(), baseDetails.isActive(), elements);
    }

    public static MutableComponent createDetailsTranslation(final String name, final Object... args) {
        return createTranslation("gui", "network_monitor.details." + name, args);
    }

    public static Component createFuzzyModeText(final boolean fuzzyMode) {
        return createDetailsTranslation("fuzzy_mode",
            createTranslation("gui", fuzzyMode ? "fuzzy_mode.on" : "fuzzy_mode.off"));
    }

    private static Component createAccessModeText(final AccessMode accessMode) {
        return switch (accessMode) {
            case INSERT_EXTRACT -> createTranslation("gui", "access_mode.insert_extract");
            case INSERT -> createTranslation("gui", "access_mode.insert");
            case EXTRACT -> createTranslation("gui", "access_mode.extract");
        };
    }

    public static Component createFilterModeText(final FilterMode filterMode) {
        return switch (filterMode) {
            case ALLOW -> createTranslation("gui", "filter_mode.allow");
            case BLOCK -> createTranslation("gui", "filter_mode.block");
        };
    }

    public static List<Optional<ResourceAmount>> getResourceAmounts(final ResourceContainer container) {
        final List<Optional<ResourceAmount>> resources = new ArrayList<>(container.size());
        for (int i = 0; i < container.size(); ++i) {
            resources.add(Optional.ofNullable(container.get(i)));
        }
        return resources;
    }

    public static List<Optional<ResourceKey>> getResources(final ResourceContainer container) {
        final List<Optional<ResourceKey>> resources = new ArrayList<>(container.size());
        for (int i = 0; i < container.size(); ++i) {
            resources.add(Optional.ofNullable(container.getResource(i)));
        }
        return resources;
    }
}
