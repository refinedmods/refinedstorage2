package com.refinedmods.refinedstorage.common.storage.diskdrive;

import com.refinedmods.refinedstorage.api.network.impl.node.storage.StorageNetworkNode;
import com.refinedmods.refinedstorage.api.network.node.MergedNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.resource.filter.FilterMode;
import com.refinedmods.refinedstorage.api.storage.AccessMode;
import com.refinedmods.refinedstorage.api.storage.limited.LimitedStorage;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.content.BlockEntities;
import com.refinedmods.refinedstorage.common.content.ContentNames;
import com.refinedmods.refinedstorage.common.storage.AbstractDiskContainerBlockEntity;
import com.refinedmods.refinedstorage.common.storage.MergedStorageContentsElement;
import com.refinedmods.refinedstorage.common.storage.StorageConfigurationContainerImpl;
import com.refinedmods.refinedstorage.common.support.AnalogOutputSignal;
import com.refinedmods.refinedstorage.common.support.FilterWithFuzzyMode;
import com.refinedmods.refinedstorage.common.support.network.PlatformNetworkNodeTypes;
import com.refinedmods.refinedstorage.common.support.tooltip.ConfigurationTooltipBuilder;

import java.util.Set;
import java.util.function.UnaryOperator;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public abstract class AbstractDiskDriveBlockEntity extends AbstractDiskContainerBlockEntity<StorageNetworkNode> {
    static final int AMOUNT_OF_DISKS = 8;

    private final StorageConfigurationContainerImpl configContainer;
    private final AnalogOutputSignal analogOutputSignal = new AnalogOutputSignal(
        this,
        () -> mainNetworkNode.getStored(LimitedStorage.class::isInstance),
        () -> mainNetworkNode.getCapacity(LimitedStorage.class::isInstance)
    );

    protected AbstractDiskDriveBlockEntity(final BlockPos pos, final BlockState state) {
        super(BlockEntities.INSTANCE.getDiskDrive(), pos, state, new StorageNetworkNode(
            PlatformNetworkNodeTypes.DISK_DRIVE,
            Platform.INSTANCE.getConfig().getDiskDrive().getEnergyUsage(),
            Platform.INSTANCE.getConfig().getDiskDrive().getEnergyUsagePerDisk(),
            AMOUNT_OF_DISKS
        ));
        this.configContainer = new StorageConfigurationContainerImpl(
            mainNetworkNode.getStorageConfiguration(),
            filter,
            this::setChanged,
            this::getRedstoneMode,
            this::setRedstoneMode
        );
    }

    void updateAnalogOutputSignalIfNecessary() {
        analogOutputSignal.updateIfNecessary();
    }

    int getAnalogOutputSignal() {
        return analogOutputSignal.get();
    }

    @Override
    public void mergeDetails(final MergedNetworkNodeDetails details) {
        MergedStorageContentsElement.register(details);
    }

    @Override
    protected void setFilters(final Set<ResourceKey> filters) {
        mainNetworkNode.getStorageConfiguration().setFilters(filters);
    }

    void setFilterMode(final FilterMode mode) {
        mainNetworkNode.getStorageConfiguration().setFilterMode(mode);
        setChanged();
    }

    void setFuzzyMode(final boolean fuzzyMode) {
        filter.setFuzzyMode(fuzzyMode);
    }

    void setAccessMode(final AccessMode accessMode) {
        mainNetworkNode.getStorageConfiguration().setAccessMode(accessMode);
    }

    void setVoidExcess(final boolean voidExcess) {
        mainNetworkNode.getStorageConfiguration().setVoidExcess(voidExcess);
    }

    void setInsertPriority(final int priority) {
        mainNetworkNode.getStorageConfiguration().setInsertPriority(priority);
    }

    void setExtractPriority(final int priority) {
        mainNetworkNode.getStorageConfiguration().setExtractPriority(priority);
    }

    static void addConfigurationToTooltip(final ValueInput input, final ConfigurationTooltipBuilder builder) {
        addRedstoneModeToTooltip(input, builder);
        StorageConfigurationContainerImpl.addToTooltip(input, builder);
        FilterWithFuzzyMode.addToTooltip(input, builder);
        addDisksToTooltip(input, builder);
    }

    @Override
    protected void setNormalizer(final UnaryOperator<ResourceKey> normalizer) {
        mainNetworkNode.getStorageConfiguration().setNormalizer(normalizer);
    }

    @Override
    public void readConfiguration(final ValueInput input) {
        super.readConfiguration(input);
        configContainer.read(input);
    }

    @Override
    public void writeConfiguration(final ValueOutput output) {
        super.writeConfiguration(output);
        configContainer.store(output);
    }

    @Override
    public Component getName() {
        return overrideName(ContentNames.DISK_DRIVE);
    }

    @Override
    public AbstractContainerMenu createMenu(final int syncId, final Inventory inv, final Player player) {
        return new DiskDriveContainerMenu(
            syncId,
            player,
            diskInventory,
            filter.getFilterContainer(),
            configContainer,
            new EmptyStorageDiskInfoAccessor(),
            p -> Container.stillValidBlockEntity(this, p)
        );
    }
}
