package com.refinedmods.refinedstorage.common.storage.storageblock;

import com.refinedmods.refinedstorage.api.network.impl.node.AbstractStorageContainerNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.StorageContentsNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.impl.node.storage.StorageNetworkNode;
import com.refinedmods.refinedstorage.api.network.node.MergedNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.resource.filter.FilterMode;
import com.refinedmods.refinedstorage.api.storage.AccessMode;
import com.refinedmods.refinedstorage.api.storage.Storage;
import com.refinedmods.refinedstorage.api.storage.limited.LimitedStorage;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.networking.PlatformNetworkNodeDetailsProvider;
import com.refinedmods.refinedstorage.common.api.storage.SerializableStorage;
import com.refinedmods.refinedstorage.common.api.storage.StorageBlockData;
import com.refinedmods.refinedstorage.common.api.storage.StorageBlockEntity;
import com.refinedmods.refinedstorage.common.api.storage.StorageBlockProvider;
import com.refinedmods.refinedstorage.common.api.storage.StorageRepository;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceContainer;
import com.refinedmods.refinedstorage.common.content.DataComponents;
import com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsBuilderImpl;
import com.refinedmods.refinedstorage.common.storage.MergedStorageContentsElement;
import com.refinedmods.refinedstorage.common.storage.StorageConfigurationContainerImpl;
import com.refinedmods.refinedstorage.common.support.AnalogOutputSignal;
import com.refinedmods.refinedstorage.common.support.FilterWithFuzzyMode;
import com.refinedmods.refinedstorage.common.support.containermenu.NetworkNodeExtendedMenuProvider;
import com.refinedmods.refinedstorage.common.support.network.AbstractBaseNetworkNodeContainerBlockEntity;
import com.refinedmods.refinedstorage.common.support.network.PlatformNetworkNodeTypes;
import com.refinedmods.refinedstorage.common.support.resource.ResourceContainerData;
import com.refinedmods.refinedstorage.common.support.resource.ResourceContainerImpl;
import com.refinedmods.refinedstorage.common.support.tooltip.ConfigurationTooltipBuilder;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamEncoder;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StorageBlockBlockEntity extends AbstractBaseNetworkNodeContainerBlockEntity<StorageNetworkNode>
    implements NetworkNodeExtendedMenuProvider<StorageBlockData>, StorageBlockEntity,
    AbstractStorageContainerNetworkNode.Provider, PlatformNetworkNodeDetailsProvider {
    private static final Logger LOGGER = LoggerFactory.getLogger(StorageBlockBlockEntity.class);

    private static final String TAG_STORAGE_ID = "sid";

    protected final StorageConfigurationContainerImpl configContainer;
    private final FilterWithFuzzyMode filter;
    private final Component displayName;
    private final StorageBlockProvider storageBlockProvider;
    private final AnalogOutputSignal analogOutputSignal = new AnalogOutputSignal(
        this,
        () -> mainNetworkNode.getStored(LimitedStorage.class::isInstance),
        () -> mainNetworkNode.getCapacity(LimitedStorage.class::isInstance)
    );

    @Nullable
    private UUID storageId;

    public StorageBlockBlockEntity(final BlockPos pos,
                                   final BlockState state,
                                   final StorageBlockProvider provider) {
        super(provider.getBlockEntityType(), pos, state, new StorageNetworkNode(PlatformNetworkNodeTypes.STORAGE_BLOCK,
            provider.getEnergyUsage(), 0, 1));
        this.filter = FilterWithFuzzyMode.createAndListenForUniqueFilters(
            ResourceContainerImpl.createForFilter(provider.getResourceFactory()),
            this::setChanged,
            this::setFilters
        );
        this.configContainer = new StorageConfigurationContainerImpl(
            mainNetworkNode.getStorageConfiguration(),
            filter,
            this::setChanged,
            this::getRedstoneMode,
            this::setRedstoneMode
        );
        mainNetworkNode.getStorageConfiguration().setNormalizer(filter.createNormalizer());
        this.displayName = provider.getDisplayName();
        this.storageBlockProvider = provider;
    }

    @Override
    public void setLevel(final Level level) {
        super.setLevel(level);
        if (level.isClientSide()) {
            return;
        }
        if (storageId == null) {
            // We are a new block entity, or:
            // - We are placed with NBT:
            //   (#setLevel(Level) -> #loadAdditional(ValueInput)),
            // - We are placed with an existing storage ID:
            //   (#setLevel(Level) -> StorageContainerItemHelper#transferToBlockEntity() -> #setStorageId(UUID)).
            // In both cases listed above we need to clean up the storage we create here.
            storageId = UUID.randomUUID();
            LOGGER.debug("Creating new storage with ID {} for new block entity", storageId);
            final StorageRepository storageRepository = RefinedStorageApi.INSTANCE.getStorageRepository(level);
            final SerializableStorage storage = storageBlockProvider.createStorage(storageRepository::markAsChanged);
            storageRepository.set(storageId, storage);
        }
        mainNetworkNode.setProvider(this);
    }

    void updateAnalogOutputSignalIfNecessary() {
        analogOutputSignal.updateIfNecessary();
    }

    int getAnalogOutputSignal() {
        return analogOutputSignal.get();
    }

    @Override
    public void loadAdditional(final ValueInput input) {
        input.read(TAG_STORAGE_ID, UUIDUtil.CODEC).ifPresent(this::setStorageId);
        super.loadAdditional(input);
    }

    @Override
    public void readConfiguration(final ValueInput input) {
        super.readConfiguration(input);
        configContainer.read(input);
        filter.read(input);
    }

    @Override
    public void saveAdditional(final ValueOutput output) {
        super.saveAdditional(output);
        if (storageId != null) {
            output.store(TAG_STORAGE_ID, UUIDUtil.CODEC, storageId);
        }
    }

    static void addConfigurationToTooltip(final ValueInput input, final ConfigurationTooltipBuilder builder) {
        addRedstoneModeToTooltip(input, builder);
        StorageConfigurationContainerImpl.addToTooltip(input, builder);
        FilterWithFuzzyMode.addToTooltip(input, builder);
    }

    @Override
    protected void collectImplicitComponents(final DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(DataComponents.INSTANCE.getStorageReference(), storageId);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(final ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard(TAG_STORAGE_ID);
    }

    @Override
    public void writeConfiguration(final ValueOutput output) {
        super.writeConfiguration(output);
        configContainer.store(output);
        filter.store(output);
    }

    @Override
    public void setStorageId(final UUID storageId) {
        LOGGER.debug("Setting storage ID to {}", storageId);
        tryRemoveCurrentStorage(storageId);
        this.storageId = storageId;
        mainNetworkNode.onStorageChanged();
    }

    private void tryRemoveCurrentStorage(final UUID newStorageId) {
        if (level == null || storageId == null || storageId.equals(newStorageId)) {
            return;
        }
        // We got placed through NBT:
        //   #setLevel(Level) -> #loadAdditional(ValueInput))
        // or, we got placed with an existing storage ID:
        //   #setLevel(Level) -> StorageContainerItemHelper#transferToBlockEntity() -> #setStorageId(UUID)
        // Clean up the storage created earlier in #setLevel(Level).
        LOGGER.debug("Updating storage ID from {} to {}. Removing old storage", storageId, newStorageId);
        final StorageRepository storageRepository = RefinedStorageApi.INSTANCE.getStorageRepository(level);
        storageRepository.removeIfEmpty(storageId).ifPresentOrElse(
            _ -> LOGGER.debug("Storage {} successfully removed", storageId),
            () -> LOGGER.warn("Storage {} could not be removed", storageId)
        );
    }

    @Override
    public NetworkNodeDetails wrap(final NetworkNodeDetails details) {
        if (!(details instanceof StorageContentsNetworkNodeDetails storageDetails)) {
            return details;
        }
        return new NetworkNodeDetailsBuilderImpl()
            .storage(storageDetails, filter)
            .build(details);
    }

    @Override
    public void mergeDetails(final MergedNetworkNodeDetails details) {
        MergedStorageContentsElement.register(details);
    }

    void setFilters(final Set<ResourceKey> filters) {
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

    public void setInsertPriority(final int priority) {
        mainNetworkNode.getStorageConfiguration().setInsertPriority(priority);
    }

    public void setExtractPriority(final int priority) {
        mainNetworkNode.getStorageConfiguration().setExtractPriority(priority);
    }

    @Override
    @Nullable
    public UUID getStorageId() {
        return storageId;
    }

    protected final ResourceContainer getFilterContainer() {
        return filter.getFilterContainer();
    }

    @Override
    public StorageBlockData getMenuData() {
        return new StorageBlockData(
            mainNetworkNode.getStored(),
            mainNetworkNode.getCapacity(),
            ResourceContainerData.of(filter.getFilterContainer()).resources()
        );
    }

    @Override
    public StreamEncoder<RegistryFriendlyByteBuf, StorageBlockData> getMenuCodec() {
        return RefinedStorageApi.INSTANCE.getStorageBlockDataStreamCodec();
    }

    @Override
    public Optional<Storage> resolve(final int index) {
        if (level == null || storageId == null) {
            return Optional.empty();
        }
        final StorageRepository storageRepository = RefinedStorageApi.INSTANCE.getStorageRepository(level);
        return storageRepository.get(storageId).map(Storage.class::cast);
    }

    @Override
    public Component getName() {
        return overrideName(displayName);
    }

    @Override
    public AbstractContainerMenu createMenu(final int syncId, final Inventory inventory, final Player player) {
        return new StorageBlockContainerMenu(
            storageBlockProvider.getMenuType(),
            syncId,
            player,
            filter.getFilterContainer(),
            configContainer,
            p -> Container.stillValidBlockEntity(this, p)
        );
    }
}
