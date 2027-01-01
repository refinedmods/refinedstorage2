package com.refinedmods.refinedstorage.common.iface;

import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.network.impl.node.iface.InterfaceAutocraftingTask;
import com.refinedmods.refinedstorage.api.network.impl.node.iface.InterfaceNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.iface.InterfaceTransferResult;
import com.refinedmods.refinedstorage.api.network.impl.node.iface.externalstorage.InterfaceExternalStorageProvider;
import com.refinedmods.refinedstorage.api.network.impl.node.iface.externalstorage.InterfaceExternalStorageProviderImpl;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.networking.PlatformNetworkNodeDetailsProvider;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceContainer;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceContainerContents;
import com.refinedmods.refinedstorage.common.autocrafting.OwnedAutocraftingTasksCodec;
import com.refinedmods.refinedstorage.common.content.BlockEntities;
import com.refinedmods.refinedstorage.common.content.ContentNames;
import com.refinedmods.refinedstorage.common.content.Items;
import com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsBuilderImpl;
import com.refinedmods.refinedstorage.common.support.FilterWithFuzzyMode;
import com.refinedmods.refinedstorage.common.support.containermenu.NetworkNodeExtendedMenuProvider;
import com.refinedmods.refinedstorage.common.support.exportingindicator.ExportingIndicator;
import com.refinedmods.refinedstorage.common.support.exportingindicator.ExportingIndicators;
import com.refinedmods.refinedstorage.common.support.network.AbstractBaseNetworkNodeContainerBlockEntity;
import com.refinedmods.refinedstorage.common.support.network.PlatformNetworkNodeTypes;
import com.refinedmods.refinedstorage.common.support.resource.ResourceCodecs;
import com.refinedmods.refinedstorage.common.support.resource.ResourceContainerData;
import com.refinedmods.refinedstorage.common.support.resource.ResourceContainerImpl;
import com.refinedmods.refinedstorage.common.support.tooltip.ConfigurationTooltipBuilder;
import com.refinedmods.refinedstorage.common.upgrade.UpgradeContainer;
import com.refinedmods.refinedstorage.common.upgrade.UpgradeDestinations;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamEncoder;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsBuilderImpl.createDetailsTranslation;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsBuilderImpl.createFuzzyModeText;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsBuilderImpl.getResourceAmounts;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;

public class InterfaceBlockEntity extends AbstractBaseNetworkNodeContainerBlockEntity<InterfaceNetworkNode>
    implements Clearable, NetworkNodeExtendedMenuProvider<InterfaceData>, PlatformNetworkNodeDetailsProvider {
    private static final String TAG_EXPORT_ITEMS = "ei";
    private static final int EXPORT_SLOTS = 9;
    private static final String TAG_UPGRADES = "upgr";
    private static final String TAG_AUTOCRAFTING_TASKS = "autocraftingTasks";
    private static final Codec<Map<TaskId, InterfaceAutocraftingTask>> AUTOCRAFTING_TASKS_CODEC =
        OwnedAutocraftingTasksCodec.create(RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.INT.fieldOf("slot").forGetter(InterfaceAutocraftingTask::slot),
            ResourceCodecs.NATIVE_CODEC.fieldOf("resource").forGetter(InterfaceAutocraftingTask::resource)
        ).apply(instance, InterfaceAutocraftingTask::new)));
    private static final Component EXPORTING = createTranslation("misc", "configuration.interface.exporting");
    private static final Component EXPORTED = createTranslation("misc", "configuration.interface.exported");

    private final UpgradeContainer upgradeContainer;
    private final FilterWithFuzzyMode filter;
    private final ExportedResourcesContainer exportedResources;
    private final Container exportedResourcesAsContainer;
    private final InterfaceExternalStorageProvider externalStorageProvider;

    public InterfaceBlockEntity(final BlockPos pos, final BlockState state) {
        super(
            BlockEntities.INSTANCE.getInterface(),
            pos,
            state,
            new InterfaceNetworkNode(
                PlatformNetworkNodeTypes.INTERFACE,
                Platform.INSTANCE.getConfig().getInterface().getEnergyUsage()
            )
        );
        this.mainNetworkNode.setTransferQuotaProvider(InterfaceBlockEntity::getTransferQuota);
        this.mainNetworkNode.setAutocraftingTasksListener(this::setChanged);
        this.upgradeContainer = new UpgradeContainer(1, UpgradeDestinations.INTERFACE, (c, upgradeEnergyUsage) -> {
            final long baseEnergyUsage = Platform.INSTANCE.getConfig().getInterface().getEnergyUsage();
            mainNetworkNode.setEnergyUsage(baseEnergyUsage + upgradeEnergyUsage);
            final boolean autocrafting = c.has(Items.INSTANCE.getAutocraftingUpgrade());
            mainNetworkNode.setAutocrafting(autocrafting);
        }, this::setChanged);
        this.filter = FilterWithFuzzyMode.create(createFilterContainer(), () -> {
            setChanged();
            mainNetworkNode.onFiltersChanged();
        });
        this.exportedResources = createExportedResourcesContainer(filter);
        this.exportedResources.setListener(() -> {
            setChanged();
            mainNetworkNode.onExportedResourcesChanged();
        });
        this.mainNetworkNode.setExportState(exportedResources);
        this.exportedResourcesAsContainer = exportedResources.toItemContainer();
        this.externalStorageProvider = new InterfaceExternalStorageProviderImpl(mainNetworkNode);
    }

    static void addConfigurationToTooltip(final ValueInput input, final ConfigurationTooltipBuilder builder) {
        addRedstoneModeToTooltip(input, builder);
        FilterWithFuzzyMode.addToTooltipWithAmounts(input, builder, EXPORTING);
        input.read(TAG_EXPORT_ITEMS, ResourceCodecs.CONTAINER_CONTENTS_CODEC)
            .ifPresent(exported -> builder.resourceAmounts(EXPORTED, exported));
        input.read(TAG_UPGRADES, ItemContainerContents.CODEC).ifPresent(builder::upgrades);
    }

    static ResourceContainer createFilterContainer() {
        return new ResourceContainerImpl(
            EXPORT_SLOTS,
            InterfaceBlockEntity::getTransferQuota,
            RefinedStorageApi.INSTANCE.getItemResourceFactory(),
            RefinedStorageApi.INSTANCE.getAlternativeResourceFactories()
        );
    }

    static ResourceContainer createFilterContainer(final InterfaceData interfaceData) {
        final ResourceContainer filterContainer = createFilterContainer();
        final ResourceContainerData resourceContainerData = interfaceData.filterContainerData();
        for (int i = 0; i < resourceContainerData.resources().size(); ++i) {
            final int ii = i;
            resourceContainerData.resources().get(i).ifPresent(resource -> filterContainer.set(ii, resource));
        }
        return filterContainer;
    }

    static ExportedResourcesContainer createExportedResourcesContainer(final FilterWithFuzzyMode filter) {
        return new ExportedResourcesContainer(EXPORT_SLOTS, filter);
    }

    static ResourceContainer createExportedResourcesContainer(final InterfaceData interfaceData,
                                                              final FilterWithFuzzyMode filter) {
        final ExportedResourcesContainer exportedResourcesContainer = createExportedResourcesContainer(filter);
        final ResourceContainerData resourceContainerData = interfaceData.exportedResourcesContainerData();
        for (int i = 0; i < resourceContainerData.resources().size(); ++i) {
            final int ii = i;
            resourceContainerData.resources().get(i).ifPresent(
                resource -> exportedResourcesContainer.set(ii, resource)
            );
        }
        return exportedResourcesContainer;
    }

    static long getTransferQuota(final ResourceKey resource) {
        if (resource instanceof PlatformResourceKey platformResource) {
            return platformResource.getInterfaceExportLimit();
        }
        return 0;
    }

    @Override
    public void saveAdditional(final ValueOutput output) {
        super.saveAdditional(output);
        output.store(TAG_EXPORT_ITEMS, ResourceCodecs.CONTAINER_CONTENTS_CODEC,
            ResourceContainerContents.of(exportedResources));
        output.store(TAG_UPGRADES, ItemContainerContents.CODEC,
            ItemContainerContents.fromItems(upgradeContainer.getItems()));
        output.store(TAG_AUTOCRAFTING_TASKS, AUTOCRAFTING_TASKS_CODEC, mainNetworkNode.getAutocraftingTasks());
    }

    @Override
    public void writeConfiguration(final ValueOutput output) {
        super.writeConfiguration(output);
        filter.store(output);
    }

    @Override
    public void loadAdditional(final ValueInput input) {
        input.read(TAG_EXPORT_ITEMS, ResourceCodecs.CONTAINER_CONTENTS_CODEC).ifPresent(exportedResources::load);
        input.read(TAG_UPGRADES, ItemContainerContents.CODEC).ifPresent(upgradeContainer::load);
        input.read(TAG_AUTOCRAFTING_TASKS, AUTOCRAFTING_TASKS_CODEC)
            .ifPresent(mainNetworkNode::setAutocraftingTasks);
        super.loadAdditional(input);
    }

    @Override
    public void readConfiguration(final ValueInput input) {
        super.readConfiguration(input);
        filter.read(input);
    }

    @Override
    public List<ItemStack> getUpgrades() {
        return upgradeContainer.getUpgrades();
    }

    @Override
    public boolean addUpgrade(final ItemStack upgradeStack) {
        return upgradeContainer.addUpgrade(upgradeStack);
    }

    boolean isFuzzyMode() {
        return filter.isFuzzyMode();
    }

    void setFuzzyMode(final boolean fuzzyMode) {
        filter.setFuzzyMode(fuzzyMode);
    }

    void clearFilters() {
        filter.getFilterContainer().clear();
    }

    void setFilters(final List<ResourceAmount> filters) {
        for (int i = 0; i < filters.size(); i++) {
            filter.getFilterContainer().set(i, filters.get(i));
        }
    }

    public ExportedResourcesContainer getExportedResources() {
        return exportedResources;
    }

    public Container getExportedResourcesAsContainer() {
        return exportedResourcesAsContainer;
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(final int syncId, final Inventory inventory, final Player player) {
        return new InterfaceContainerMenu(
            syncId,
            player,
            this,
            filter.getFilterContainer(),
            exportedResources,
            exportedResourcesAsContainer,
            upgradeContainer,
            getExportingIndicators()
        );
    }

    private ExportingIndicators getExportingIndicators() {
        return new ExportingIndicators(
            filter.getFilterContainer(),
            i -> toExportingIndicator(mainNetworkNode.getLastResult(i)),
            true
        );
    }

    private ExportingIndicator toExportingIndicator(@Nullable final InterfaceTransferResult result) {
        return switch (result) {
            case STORAGE_DOES_NOT_ACCEPT_RESOURCE -> ExportingIndicator.DESTINATION_DOES_NOT_ACCEPT_RESOURCE;
            case RESOURCE_MISSING -> ExportingIndicator.RESOURCE_MISSING;
            case AUTOCRAFTING_STARTED -> ExportingIndicator.AUTOCRAFTING_WAS_STARTED;
            case AUTOCRAFTING_MISSING_RESOURCES -> ExportingIndicator.AUTOCRAFTING_MISSING_RESOURCES;
            case null, default -> ExportingIndicator.NONE;
        };
    }

    @Override
    public NetworkNodeDetails wrap(final NetworkNodeDetails details) {
        return new NetworkNodeDetailsBuilderImpl()
            .text(createDetailsTranslation("interface.exporting"), createFuzzyModeText(filter.isFuzzyMode()))
            .resourceAmounts(getResourceAmounts(filter.getFilterContainer()))
            .text(createDetailsTranslation("interface.exported"))
            .resourceAmounts(getResourceAmounts(exportedResources))
            .upgrades(upgradeContainer)
            .build(details);
    }

    @Override
    public InterfaceData getMenuData() {
        return new InterfaceData(
            ResourceContainerData.of(filter.getFilterContainer()),
            ResourceContainerData.of(exportedResources),
            getExportingIndicators().getAll()
        );
    }

    @Override
    public StreamEncoder<RegistryFriendlyByteBuf, InterfaceData> getMenuCodec() {
        return InterfaceData.STREAM_CODEC;
    }

    @Override
    public Component getName() {
        return overrideName(ContentNames.INTERFACE);
    }

    @Override
    public void preRemoveSideEffects(final BlockPos pos, final BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null) {
            final NonNullList<ItemStack> drops = NonNullList.create();
            for (int i = 0; i < exportedResourcesAsContainer.getContainerSize(); ++i) {
                drops.add(exportedResourcesAsContainer.getItem(i));
            }
            drops.addAll(upgradeContainer.getDrops());
            Containers.dropContents(level, pos, drops);
        }
    }

    @Override
    public final void clearContent() {
        exportedResourcesAsContainer.clearContent();
        upgradeContainer.clearContent();
    }

    InterfaceExternalStorageProvider getExternalStorageProvider() {
        return externalStorageProvider;
    }

    InterfaceNetworkNode getInterface() {
        return mainNetworkNode;
    }
}
