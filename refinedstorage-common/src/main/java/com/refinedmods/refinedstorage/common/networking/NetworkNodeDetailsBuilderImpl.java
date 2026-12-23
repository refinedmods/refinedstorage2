package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.impl.node.MergedStorageContentsNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.impl.node.StorageConfigurationDetails;
import com.refinedmods.refinedstorage.api.network.impl.node.StorageContentsNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.resource.filter.FilterMode;
import com.refinedmods.refinedstorage.api.storage.AccessMode;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsBuilder;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsElement;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceContainer;
import com.refinedmods.refinedstorage.common.support.FilterWithFuzzyMode;
import com.refinedmods.refinedstorage.common.support.SchedulingModeType;
import com.refinedmods.refinedstorage.common.upgrade.UpgradeContainer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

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
    private final List<Boolean> indented = new ArrayList<>();
    private boolean indent;

    private void add(final NetworkNodeDetailsElement element) {
        elements.add(element);
        indented.add(indent);
    }

    public NetworkNodeDetailsBuilderImpl indented(final Consumer<NetworkNodeDetailsBuilderImpl> indentedBuilder) {
        final boolean wasIndented = indent;
        indent = true;
        indentedBuilder.accept(this);
        indent = wasIndented;
        return this;
    }

    @Override
    public NetworkNodeDetailsBuilderImpl text(final Component text) {
        add(new NetworkNodeDetailsElements.Text(text));
        return this;
    }

    @Override
    public NetworkNodeDetailsBuilderImpl text(final Component text, final Component rightText) {
        add(new NetworkNodeDetailsElements.Text(text, rightText));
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
        add(new NetworkNodeDetailsElements.Resources(resources));
        return this;
    }

    @Override
    public NetworkNodeDetailsBuilderImpl resourceAmounts(final List<Optional<ResourceAmount>> resources) {
        add(new NetworkNodeDetailsElements.ResourceAmounts(resources));
        return this;
    }

    @Override
    public NetworkNodeDetailsBuilderImpl progress(final long stored, final long capacity) {
        add(new NetworkNodeDetailsElements.Progress(stored, capacity, true));
        return this;
    }

    public NetworkNodeDetailsBuilderImpl energy(final long stored, final long capacity) {
        add(new NetworkNodeDetailsElements.Energy(stored, capacity));
        return this;
    }

    public NetworkNodeDetailsBuilderImpl storageContents(final long stored, final List<ResourceAmount> contents) {
        add(new NetworkNodeDetailsElements.Progress(stored, 0, false));
        add(new NetworkNodeDetailsElements.StorageContents(contents));
        return this;
    }

    public NetworkNodeDetailsBuilderImpl storage(final StorageContentsNetworkNodeDetails details,
                                                 final FilterWithFuzzyMode filter) {
        add(new NetworkNodeDetailsElements.Progress(
            details.getStored(),
            details.getCapacity(),
            details.hasCapacity()
        ));
        storageConfiguration(details.getConfiguration(), filter);
        add(new NetworkNodeDetailsElements.StorageContents(details.getContents()));
        return this;
    }

    public NetworkNodeDetailsBuilderImpl storage(final MergedStorageContentsNetworkNodeDetails merged) {
        add(new NetworkNodeDetailsElements.Progress(
            merged.getStored(),
            merged.getCapacity(),
            merged.hasCapacity()
        ));
        add(new NetworkNodeDetailsElements.StorageContents(List.copyOf(merged.getContents().copyState())));
        return this;
    }

    private void storageConfiguration(final StorageConfigurationDetails configuration,
                                      final FilterWithFuzzyMode filter) {
        filters(configuration.filterMode(), filter);
        accessModeAndPriority(configuration.accessMode(), configuration.insertPriority(),
            configuration.extractPriority());
        if (configuration.voidExcess()) {
            property("void_excess");
        }
    }

    public NetworkNodeDetailsBuilderImpl accessModeAndPriority(final AccessMode accessMode,
                                                               final int insertPriority,
                                                               final int extractPriority) {
        property("access_mode", createAccessModeText(accessMode));
        if (insertPriority == extractPriority) {
            property("priority", insertPriority);
        } else {
            property("insert_priority", insertPriority);
            property("extract_priority", extractPriority);
        }
        return this;
    }

    @Override
    public NetworkNodeDetailsBuilderImpl items(final Component title, final List<ItemStack> items) {
        text(title);
        add(new NetworkNodeDetailsElements.Items(items));
        return this;
    }

    @Override
    public NetworkNodeDetailsBuilderImpl patterns(final Component title, final List<ItemStack> patterns) {
        text(title);
        add(new NetworkNodeDetailsElements.Patterns(patterns));
        return this;
    }

    @Override
    public NetworkNodeDetailsBuilderImpl element(final NetworkNodeDetailsElement element) {
        add(element);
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
        return new PlatformNetworkNodeDetails(details.getEnergyUsage(), details.isActive(), elements, indented);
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
