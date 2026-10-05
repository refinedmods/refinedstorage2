package com.refinedmods.refinedstorage.common;

import com.refinedmods.refinedstorage.api.autocrafting.Pattern;
import com.refinedmods.refinedstorage.api.core.component.ComponentMapFactory;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.NetworkBuilder;
import com.refinedmods.refinedstorage.api.network.NetworkComponent;
import com.refinedmods.refinedstorage.api.network.energy.EnergyStorage;
import com.refinedmods.refinedstorage.api.network.impl.NetworkBuilderImpl;
import com.refinedmods.refinedstorage.api.network.impl.NetworkFactory;
import com.refinedmods.refinedstorage.api.network.node.NetworkNode;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeType;
import com.refinedmods.refinedstorage.api.network.security.SecurityPolicy;
import com.refinedmods.refinedstorage.api.resource.repository.ResourceRepositoryMapper;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.autocrafting.PatternProviderItem;
import com.refinedmods.refinedstorage.common.api.constructordestructor.ConstructorStrategyFactory;
import com.refinedmods.refinedstorage.common.api.constructordestructor.DestructorStrategyFactory;
import com.refinedmods.refinedstorage.common.api.exporter.ExporterTransferStrategyFactory;
import com.refinedmods.refinedstorage.common.api.grid.Grid;
import com.refinedmods.refinedstorage.common.api.grid.GridSynchronizer;
import com.refinedmods.refinedstorage.common.api.grid.strategy.GridExtractionStrategy;
import com.refinedmods.refinedstorage.common.api.grid.strategy.GridExtractionStrategyFactory;
import com.refinedmods.refinedstorage.common.api.grid.strategy.GridInsertionStrategy;
import com.refinedmods.refinedstorage.common.api.grid.strategy.GridInsertionStrategyFactory;
import com.refinedmods.refinedstorage.common.api.grid.strategy.GridScrollingStrategy;
import com.refinedmods.refinedstorage.common.api.grid.strategy.GridScrollingStrategyFactory;
import com.refinedmods.refinedstorage.common.api.grid.view.GridResource;
import com.refinedmods.refinedstorage.common.api.grid.view.GridResourceType;
import com.refinedmods.refinedstorage.common.api.importer.ImporterTransferStrategyFactory;
import com.refinedmods.refinedstorage.common.api.networking.NetworkMonitorDeviceCategory;
import com.refinedmods.refinedstorage.common.api.networking.NetworkMonitorDeviceType;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsBuilder;
import com.refinedmods.refinedstorage.common.api.security.PlatformPermission;
import com.refinedmods.refinedstorage.common.api.storage.StorageBlockData;
import com.refinedmods.refinedstorage.common.api.storage.StorageBlockProvider;
import com.refinedmods.refinedstorage.common.api.storage.StorageContainerItemHelper;
import com.refinedmods.refinedstorage.common.api.storage.StorageRepository;
import com.refinedmods.refinedstorage.common.api.storage.StorageType;
import com.refinedmods.refinedstorage.common.api.storage.externalstorage.ExternalStorageProviderFactory;
import com.refinedmods.refinedstorage.common.api.storagemonitor.StorageMonitorExtractionStrategy;
import com.refinedmods.refinedstorage.common.api.storagemonitor.StorageMonitorInsertionStrategy;
import com.refinedmods.refinedstorage.common.api.support.energy.EnergyItemContext;
import com.refinedmods.refinedstorage.common.api.support.energy.EnergyItemHelper;
import com.refinedmods.refinedstorage.common.api.support.network.AbstractNetworkNodeContainerBlockEntity;
import com.refinedmods.refinedstorage.common.api.support.network.InWorldNetworkNodeContainer;
import com.refinedmods.refinedstorage.common.api.support.network.NetworkNodeContainerProvider;
import com.refinedmods.refinedstorage.common.api.support.network.item.NetworkItemHelper;
import com.refinedmods.refinedstorage.common.api.support.registry.PlatformRegistry;
import com.refinedmods.refinedstorage.common.api.support.resource.RecipeModIngredientConverter;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceContainerInsertStrategy;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceFactory;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceType;
import com.refinedmods.refinedstorage.common.api.support.slotreference.PlayerSlotReference;
import com.refinedmods.refinedstorage.common.api.support.slotreference.PlayerSlotReferenceProvider;
import com.refinedmods.refinedstorage.common.api.upgrade.UpgradeRegistry;
import com.refinedmods.refinedstorage.common.api.wirelesstransmitter.WirelessTransmitterRangeModifier;
import com.refinedmods.refinedstorage.common.content.ContentIds;
import com.refinedmods.refinedstorage.common.grid.NoopGridSynchronizer;
import com.refinedmods.refinedstorage.common.grid.strategy.CompositeGridExtractionStrategy;
import com.refinedmods.refinedstorage.common.grid.strategy.CompositeGridInsertionStrategy;
import com.refinedmods.refinedstorage.common.grid.strategy.CompositeGridScrollingStrategy;
import com.refinedmods.refinedstorage.common.grid.view.GridResourceRepositoryMapper;
import com.refinedmods.refinedstorage.common.networking.CompositeWirelessTransmitterRangeModifier;
import com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsBuilderImpl;
import com.refinedmods.refinedstorage.common.storage.ClientStorageRepository;
import com.refinedmods.refinedstorage.common.storage.StorageContainerItemHelperImpl;
import com.refinedmods.refinedstorage.common.storage.StorageRepositoryImpl;
import com.refinedmods.refinedstorage.common.storage.StorageTypes;
import com.refinedmods.refinedstorage.common.storage.storageblock.StorageBlock;
import com.refinedmods.refinedstorage.common.storage.storageblock.StorageBlockBlockEntity;
import com.refinedmods.refinedstorage.common.storage.storageblock.StorageBlockCodecs;
import com.refinedmods.refinedstorage.common.storage.storageblock.StorageBlockContainerMenu;
import com.refinedmods.refinedstorage.common.storagemonitor.CompositeStorageMonitorExtractionStrategy;
import com.refinedmods.refinedstorage.common.storagemonitor.CompositeStorageMonitorInsertionStrategy;
import com.refinedmods.refinedstorage.common.support.energy.EnergyItemHelperImpl;
import com.refinedmods.refinedstorage.common.support.energy.ItemBlockEnergyStorage;
import com.refinedmods.refinedstorage.common.support.energy.ItemEnergyStorage;
import com.refinedmods.refinedstorage.common.support.network.ConnectionProviderImpl;
import com.refinedmods.refinedstorage.common.support.network.InWorldNetworkNodeContainerBuilder;
import com.refinedmods.refinedstorage.common.support.network.NetworkNodeContainerProviderImpl;
import com.refinedmods.refinedstorage.common.support.network.item.NetworkItemHelperImpl;
import com.refinedmods.refinedstorage.common.support.packet.c2s.C2SPackets;
import com.refinedmods.refinedstorage.common.support.packet.s2c.S2CPackets;
import com.refinedmods.refinedstorage.common.support.registry.PlatformRegistryImpl;
import com.refinedmods.refinedstorage.common.support.resource.CompositeRecipeModIngredientConverter;
import com.refinedmods.refinedstorage.common.support.resource.FluidResourceFactory;
import com.refinedmods.refinedstorage.common.support.resource.ItemResourceFactory;
import com.refinedmods.refinedstorage.common.support.slotreference.CompositePlayerSlotReferenceProvider;
import com.refinedmods.refinedstorage.common.support.slotreference.InventoryPlayerSlotReference;
import com.refinedmods.refinedstorage.common.upgrade.UpgradeRegistryImpl;
import com.refinedmods.refinedstorage.common.util.IdentifierUtil;
import com.refinedmods.refinedstorage.common.util.ServerListener;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.stream.Collectors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;
import static java.util.Objects.requireNonNull;

public class RefinedStorageApiImpl implements RefinedStorageApi {
    private static final MutableComponent NO_PERMISSION = IdentifierUtil.createTranslation("misc", "no_permission");

    private final StorageRepository clientStorageRepository = new ClientStorageRepository(
        C2SPackets::sendStorageInfoRequest
    );
    private final ComponentMapFactory<NetworkComponent, Network> networkComponentMapFactory =
        new ComponentMapFactory<>();
    private final NetworkBuilder networkBuilder =
        new NetworkBuilderImpl(new NetworkFactory(networkComponentMapFactory));
    private final PlatformRegistry<StorageType> storageTypeRegistry = new PlatformRegistryImpl<>();
    private final PlatformRegistry<ResourceType> resourceTypeRegistry = new PlatformRegistryImpl<>();
    private final PlatformRegistry<GridSynchronizer> gridSynchronizerRegistry = new PlatformRegistryImpl<>();
    private final PlatformRegistry<GridResourceType> gridResourceTypeRegistry = new PlatformRegistryImpl<>();
    private final GridResourceRepositoryMapper gridResourceRepositoryMapper = new GridResourceRepositoryMapper(
        gridResourceTypeRegistry
    );
    private final PlatformRegistry<ImporterTransferStrategyFactory> importerTransferStrategyRegistry =
        new PlatformRegistryImpl<>();
    private final PlatformRegistry<ExporterTransferStrategyFactory> exporterTransferStrategyRegistry =
        new PlatformRegistryImpl<>();
    private final UpgradeRegistry upgradeRegistry = new UpgradeRegistryImpl();
    private final List<ExternalStorageProviderFactory> externalStorageProviderFactories = new ArrayList<>();
    private final Queue<DestructorStrategyFactory> destructorStrategyFactories = new PriorityQueue<>(
        Comparator.comparingInt(DestructorStrategyFactory::getPriority)
    );
    private final Queue<ConstructorStrategyFactory> constructorStrategyFactories = new PriorityQueue<>(
        Comparator.comparingInt(ConstructorStrategyFactory::getPriority)
    );
    private final CompositeStorageMonitorInsertionStrategy storageMonitorInsertionStrategy =
        new CompositeStorageMonitorInsertionStrategy();
    private final CompositeStorageMonitorExtractionStrategy storageMonitorExtractionStrategy =
        new CompositeStorageMonitorExtractionStrategy();
    private final CompositeRecipeModIngredientConverter ingredientConverter =
        new CompositeRecipeModIngredientConverter();
    private final StorageContainerItemHelper storageContainerItemHelper = new StorageContainerItemHelperImpl();
    private final List<GridInsertionStrategyFactory> gridInsertionStrategyFactories = new ArrayList<>();
    private final List<GridExtractionStrategyFactory> gridExtractionStrategyFactories = new ArrayList<>();
    private final List<GridScrollingStrategyFactory> gridScrollingStrategyFactories = new ArrayList<>();
    private final ResourceFactory itemResourceFactory = new ItemResourceFactory();
    private final ResourceFactory fluidResourceFactory = new FluidResourceFactory();
    private final Set<ResourceFactory> resourceFactories = new HashSet<>();
    private final CompositeWirelessTransmitterRangeModifier wirelessTransmitterRangeModifier =
        new CompositeWirelessTransmitterRangeModifier();
    private final EnergyItemHelper energyItemHelper = new EnergyItemHelperImpl();
    private final NetworkItemHelper networkItemHelper = new NetworkItemHelperImpl();
    private final PlatformRegistry<StreamCodec<RegistryFriendlyByteBuf, ? extends PlayerSlotReference>>
        playerSlotReferenceFactories = new PlatformRegistryImpl<>();
    private final Map<Class<? extends NetworkNodeDetails>,
        StreamCodec<RegistryFriendlyByteBuf, ? extends NetworkNodeDetails>>
        networkNodeDetailsFactoriesByClass = new HashMap<>();
    private final PlatformRegistry<StreamCodec<RegistryFriendlyByteBuf, ? extends NetworkNodeDetails>>
        networkNodeDetailsFactories = new PlatformRegistryImpl<>();
    private final Map<NetworkNodeType, NetworkMonitorDeviceType> networkMonitorDeviceTypes = new HashMap<>();
    private final Map<NetworkMonitorDeviceType, NetworkMonitorDeviceCategory> networkMonitorDeviceCategories
        = new HashMap<>();
    private final CompositePlayerSlotReferenceProvider playerSlotReferenceProvider =
        new CompositePlayerSlotReferenceProvider();
    private final PlatformRegistry<PlatformPermission> permissionRegistry = new PlatformRegistryImpl<>();
    private final List<ResourceContainerInsertStrategy> resourceExtractStrategies = new ArrayList<>();
    private final WeakHashMap<Level, Map<UUID, Pattern>> patternCache = new WeakHashMap<>();

    public RefinedStorageApiImpl() {
        gridSynchronizerRegistry.register(createIdentifier("off"), NoopGridSynchronizer.INSTANCE);
    }

    @Override
    public PlatformRegistry<StorageType> getStorageTypeRegistry() {
        return storageTypeRegistry;
    }

    @Override
    public StorageRepository getClientStorageRepository() {
        return clientStorageRepository;
    }

    @SuppressWarnings("DataFlowIssue") // NeoForge makes null datafixer safe
    @Override
    public StorageRepository getStorageRepository(final Level level) {
        final ServerLevel serverLevel = requireNonNull(level.getServer().getLevel(Level.OVERWORLD));
        return serverLevel.getDataStorage().computeIfAbsent(StorageRepositoryImpl.TYPE);
    }

    @Override
    public StorageContainerItemHelper getStorageContainerItemHelper() {
        return storageContainerItemHelper;
    }

    @Override
    public PlatformRegistry<ResourceType> getResourceTypeRegistry() {
        return resourceTypeRegistry;
    }

    @Override
    public PlatformRegistry<ImporterTransferStrategyFactory> getImporterTransferStrategyRegistry() {
        return importerTransferStrategyRegistry;
    }

    @Override
    public PlatformRegistry<ExporterTransferStrategyFactory> getExporterTransferStrategyRegistry() {
        return exporterTransferStrategyRegistry;
    }

    @Override
    public void addExternalStorageProviderFactory(final ExternalStorageProviderFactory factory) {
        externalStorageProviderFactories.add(factory);
    }

    @Override
    public Collection<ExternalStorageProviderFactory> getExternalStorageProviderFactories() {
        return externalStorageProviderFactories;
    }

    @Override
    public Collection<DestructorStrategyFactory> getDestructorStrategyFactories() {
        return destructorStrategyFactories;
    }

    @Override
    public void addDestructorStrategyFactory(final DestructorStrategyFactory factory) {
        destructorStrategyFactories.add(factory);
    }

    @Override
    public Collection<ConstructorStrategyFactory> getConstructorStrategyFactories() {
        return constructorStrategyFactories;
    }

    @Override
    public void addConstructorStrategyFactory(final ConstructorStrategyFactory factory) {
        constructorStrategyFactories.add(factory);
    }

    @Override
    public void addStorageMonitorExtractionStrategy(final StorageMonitorExtractionStrategy strategy) {
        storageMonitorExtractionStrategy.addStrategy(strategy);
    }

    @Override
    public StorageMonitorExtractionStrategy getStorageMonitorExtractionStrategy() {
        return storageMonitorExtractionStrategy;
    }

    @Override
    public void addStorageMonitorInsertionStrategy(final StorageMonitorInsertionStrategy strategy) {
        storageMonitorInsertionStrategy.addStrategy(strategy);
    }

    @Override
    public StorageMonitorInsertionStrategy getStorageMonitorInsertionStrategy() {
        return storageMonitorInsertionStrategy;
    }

    @Override
    public ComponentMapFactory<NetworkComponent, Network> getNetworkComponentMapFactory() {
        return networkComponentMapFactory;
    }

    @Override
    public PlatformRegistry<GridSynchronizer> getGridSynchronizerRegistry() {
        return gridSynchronizerRegistry;
    }

    @Override
    public ResourceRepositoryMapper<GridResource> getGridResourceRepositoryMapper() {
        return gridResourceRepositoryMapper;
    }

    @Override
    public PlatformRegistry<GridResourceType> getGridResourceTypeRegistry() {
        return gridResourceTypeRegistry;
    }

    @Override
    public UpgradeRegistry getUpgradeRegistry() {
        return upgradeRegistry;
    }

    @Override
    public NetworkNodeContainerProvider createNetworkNodeContainerProvider() {
        return new NetworkNodeContainerProviderImpl();
    }

    @Override
    public InWorldNetworkNodeContainer.Builder createNetworkNodeContainer(final BlockEntity blockEntity,
                                                                          final NetworkNode networkNode) {
        return new InWorldNetworkNodeContainerBuilder(blockEntity, networkNode);
    }

    @Override
    public void initializeNetworkNodeContainer(final InWorldNetworkNodeContainer container,
                                               @Nullable final Level level,
                                               @Nullable final Runnable callback) {
        if (level == null || level.isClientSide()) {
            return;
        }
        final ConnectionProviderImpl connectionProvider = new ConnectionProviderImpl(level);
        ServerListener.queue(server -> {
            // The container could've been removed by the time it has been placed, and by the time the event queue has
            // run. In that case, don't initialize the network node because it no longer exists.
            // This is a workaround for the "Carry On" mod. The mod places the block (which creates a block entity and
            // requests this network node initialization) and then overrides the placed block entity with their own
            // block entity. This triggers a new initialization, but then this one can no longer run!
            if (container.isRemoved()) {
                return;
            }
            networkBuilder.initialize(container, connectionProvider);
            if (callback != null) {
                callback.run();
            }
        });
    }

    @Override
    public void removeNetworkNodeContainer(final InWorldNetworkNodeContainer container,
                                           @Nullable final Level level) {
        if (level == null || level.isClientSide()) {
            return;
        }
        // "Carry On" mod places the block (which creates a block entity and requests network node initialization)
        // and then overrides the placed block entity with their own information.
        // However, when the placed block entity is replaced, the server event queue hasn't run yet and there is
        // no network loaded yet, even though the network node initialization was requested.
        // Stop continuing here to avoid further code failing due to a missing network.
        if (container.getNode().getNetwork() == null) {
            return;
        }
        final ConnectionProviderImpl connectionProvider = new ConnectionProviderImpl(level);
        networkBuilder.remove(container, connectionProvider);
    }

    @Override
    public void updateNetworkNodeContainer(final InWorldNetworkNodeContainer container,
                                           @Nullable final Level level) {
        if (level == null || level.isClientSide() || container.getNode().getNetwork() == null) {
            return;
        }
        final ConnectionProviderImpl connectionProvider = new ConnectionProviderImpl(level);
        networkBuilder.update(container, connectionProvider);
    }

    @Override
    public GridInsertionStrategy createGridInsertionStrategy(final AbstractContainerMenu containerMenu,
                                                             final ServerPlayer player,
                                                             final Grid grid) {
        return new CompositeGridInsertionStrategy(
            Platform.INSTANCE.getDefaultGridInsertionStrategyFactory().create(
                containerMenu,
                player,
                grid
            ),
            gridInsertionStrategyFactories.stream().map(f -> f.create(
                containerMenu,
                player,
                grid
            )).toList()
        );
    }

    @Override
    public void addGridInsertionStrategyFactory(final GridInsertionStrategyFactory insertionStrategyFactory) {
        gridInsertionStrategyFactories.add(insertionStrategyFactory);
    }

    @Override
    public void addResourceContainerInsertStrategy(final ResourceContainerInsertStrategy strategy) {
        resourceExtractStrategies.add(strategy);
    }

    @Override
    public Collection<ResourceContainerInsertStrategy> getResourceContainerInsertStrategies() {
        return Collections.unmodifiableList(resourceExtractStrategies);
    }

    @Override
    public GridExtractionStrategy createGridExtractionStrategy(final AbstractContainerMenu containerMenu,
                                                               final ServerPlayer player,
                                                               final Grid grid) {
        final List<GridExtractionStrategy> strategies = gridExtractionStrategyFactories
            .stream()
            .map(f -> f.create(containerMenu, player, grid))
            .toList();
        return new CompositeGridExtractionStrategy(strategies);
    }

    @Override
    public void addGridExtractionStrategyFactory(final GridExtractionStrategyFactory extractionStrategyFactory) {
        gridExtractionStrategyFactories.add(extractionStrategyFactory);
    }

    @Override
    public GridScrollingStrategy createGridScrollingStrategy(final AbstractContainerMenu containerMenu,
                                                             final ServerPlayer player,
                                                             final Grid grid) {
        final List<GridScrollingStrategy> strategies = gridScrollingStrategyFactories
            .stream()
            .map(f -> f.create(containerMenu, player, grid))
            .toList();
        return new CompositeGridScrollingStrategy(strategies);
    }

    @Override
    public void addGridScrollingStrategyFactory(final GridScrollingStrategyFactory scrollingStrategyFactory) {
        gridScrollingStrategyFactories.add(scrollingStrategyFactory);
    }

    @Override
    public void addResourceFactory(final ResourceFactory factory) {
        resourceFactories.add(factory);
    }

    @Override
    public ResourceFactory getItemResourceFactory() {
        return itemResourceFactory;
    }

    @Override
    public StorageType getItemStorageType() {
        return StorageTypes.ITEM;
    }

    @Override
    public ResourceFactory getFluidResourceFactory() {
        return fluidResourceFactory;
    }

    @Override
    public StorageType getFluidStorageType() {
        return StorageTypes.FLUID;
    }

    @Override
    public Set<ResourceFactory> getAlternativeResourceFactories() {
        return resourceFactories;
    }

    @Override
    public void addIngredientConverter(final RecipeModIngredientConverter converter) {
        ingredientConverter.addConverter(converter);
    }

    @Override
    public RecipeModIngredientConverter getIngredientConverter() {
        return ingredientConverter;
    }

    @Override
    public void addWirelessTransmitterRangeModifier(final WirelessTransmitterRangeModifier rangeModifier) {
        wirelessTransmitterRangeModifier.addModifier(rangeModifier);
    }

    @Override
    public WirelessTransmitterRangeModifier getWirelessTransmitterRangeModifier() {
        return wirelessTransmitterRangeModifier;
    }

    @Override
    public Optional<EnergyStorage> getEnergyStorage(final ItemStack stack, final EnergyItemContext context) {
        return Platform.INSTANCE.getEnergyStorage(stack, context);
    }

    @Override
    public EnergyItemHelper getEnergyItemHelper() {
        return energyItemHelper;
    }

    @Override
    public EnergyStorage createItemEnergyStorage(final EnergyStorage energyStorage, final ItemStack stack,
                                                 final EnergyItemContext context) {
        return new ItemEnergyStorage(stack, energyStorage, context);
    }

    @Override
    public EnergyStorage createBlockItemEnergyStorage(final EnergyStorage energyStorage, final ItemStack stack,
                                                      final BlockEntityType<?> blockEntityType,
                                                      final EnergyItemContext context) {
        return new ItemBlockEnergyStorage(energyStorage, stack, blockEntityType, context);
    }

    @Override
    public NetworkItemHelper getNetworkItemHelper() {
        return networkItemHelper;
    }

    @Override
    public PlatformRegistry<StreamCodec<RegistryFriendlyByteBuf,
        ? extends PlayerSlotReference>> getPlayerSlotReferenceFactories() {
        return playerSlotReferenceFactories;
    }

    @Override
    public void addPlayerSlotReferenceProvider(final PlayerSlotReferenceProvider provider) {
        playerSlotReferenceProvider.addProvider(provider);
    }

    @Override
    public PlayerSlotReference createPlayerInventorySlotReference(final Player player, final InteractionHand hand) {
        return InventoryPlayerSlotReference.of(player, hand);
    }

    @Override
    public void usePlayerSlotReferencedItem(final Player player, final Item... items) {
        final Set<Item> validItems = new HashSet<>(Arrays.asList(items));
        playerSlotReferenceProvider.findForUse(player, items[0], validItems)
            .ifPresent(C2SPackets::sendUseSlotReferencedItem);
    }

    @Override
    public void registerNetworkMonitorDeviceType(final NetworkNodeType nodeType,
                                                 final NetworkMonitorDeviceType type,
                                                 final NetworkMonitorDeviceCategory category) {
        networkMonitorDeviceTypes.put(nodeType, type);
        networkMonitorDeviceCategories.put(type, category);
    }

    @Override
    public NetworkMonitorDeviceType getNetworkMonitorDeviceType(final NetworkNodeType type) {
        return requireNonNull(networkMonitorDeviceTypes.get(type));
    }

    @Override
    public NetworkMonitorDeviceCategory getNetworkMonitorDeviceCategory(final NetworkMonitorDeviceType type) {
        return requireNonNull(networkMonitorDeviceCategories.get(type));
    }

    @Override
    public NetworkNodeDetailsBuilder createNetworkNodeDetailsBuilder() {
        return new NetworkNodeDetailsBuilderImpl();
    }

    @Override
    public void registerNetworkNodeDetailsFactory(
        final Identifier id,
        final Class<? extends NetworkNodeDetails> detailsClass,
        final StreamCodec<RegistryFriendlyByteBuf, ? extends NetworkNodeDetails> factory) {
        networkNodeDetailsFactoriesByClass.put(detailsClass, factory);
        networkNodeDetailsFactories.register(id, factory);
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, ? extends NetworkNodeDetails> getNetworkNodeDetailsFactory(
        final Class<? extends NetworkNodeDetails> detailsClass) {
        return requireNonNull(networkNodeDetailsFactoriesByClass.get(detailsClass));
    }

    @Override
    public PlatformRegistry<StreamCodec<RegistryFriendlyByteBuf, ? extends NetworkNodeDetails>>
        getNetworkNodeDetailsFactories() {
        return networkNodeDetailsFactories;
    }

    @Override
    public PlatformRegistry<PlatformPermission> getPermissionRegistry() {
        return permissionRegistry;
    }

    @Override
    public SecurityPolicy createDefaultSecurityPolicy() {
        return new SecurityPolicy(permissionRegistry.getAll()
            .stream()
            .filter(PlatformPermission::isAllowedByDefault)
            .collect(Collectors.toSet()));
    }

    @Override
    public void sendNoPermissionToOpenMessage(final ServerPlayer player, final Component target) {
        sendMessage(player, NO_PERMISSION, createTranslation("misc", "no_permission.open", target));
    }

    @Override
    public void sendNoPermissionMessage(final ServerPlayer player, final Component message) {
        sendMessage(player, NO_PERMISSION, message);
    }

    @Override
    public void sendMessage(final ServerPlayer player, final Component title, final Component message) {
        S2CPackets.sendMessage(player, title, message);
    }

    @Override
    public boolean canPlaceNetworkNode(final ServerPlayer player,
                                       final Level level,
                                       final BlockPos pos,
                                       final BlockState state) {
        for (final Direction direction : Direction.values()) {
            final BlockPos adjacentPos = pos.relative(direction);
            final NetworkNodeContainerProvider adjacentProvider = Platform.INSTANCE.getContainerProvider(
                level,
                adjacentPos,
                direction.getOpposite()
            );
            if (adjacentProvider == null) {
                continue;
            }
            if (!adjacentProvider.canBuild(player)) {
                RefinedStorageApi.INSTANCE.sendNoPermissionMessage(
                    player,
                    IdentifierUtil.createTranslation("misc", "no_permission.build.place", state.getBlock().getName())
                );
                return false;
            }
        }
        return true;
    }

    @Override
    public Optional<Pattern> getPattern(final ItemStack stack, final Level level) {
        if (!(stack.getItem() instanceof PatternProviderItem providerItem)) {
            return Optional.empty();
        }
        final UUID id = providerItem.getId(stack);
        if (id == null) {
            return Optional.empty();
        }
        final Map<UUID, Pattern> patternLevelCache = patternCache.computeIfAbsent(level, l -> new HashMap<>());
        return Optional.ofNullable(patternLevelCache.computeIfAbsent(
            id,
            i -> providerItem.getPattern(stack, level).orElse(null)
        ));
    }

    @Override
    public Identifier getCreativeModeTabId() {
        return ContentIds.CREATIVE_MODE_TAB;
    }

    @Override
    public Identifier getColoredCreativeModeTabId() {
        return ContentIds.COLORED_CREATIVE_MODE_TAB;
    }

    @Override
    public AbstractNetworkNodeContainerBlockEntity<?> createStorageBlockEntity(final BlockPos pos,
                                                                               final BlockState state,
                                                                               final StorageBlockProvider provider) {
        return new StorageBlockBlockEntity(pos, state, provider);
    }

    @Override
    public Block createStorageBlock(final BlockBehaviour.Properties properties, final StorageBlockProvider provider) {
        return new StorageBlock<>(properties, provider);
    }

    @Override
    public AbstractContainerMenu createStorageBlockContainerMenu(final int syncId,
                                                                 final Player player,
                                                                 final StorageBlockData data,
                                                                 final ResourceFactory resourceFactory,
                                                                 final MenuType<?> menuType) {
        return new StorageBlockContainerMenu(
            menuType,
            syncId,
            player,
            data,
            resourceFactory
        );
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, StorageBlockData> getStorageBlockDataStreamCodec() {
        return StorageBlockCodecs.STREAM_CODEC;
    }

    @Override
    public boolean isEnergyRequired() {
        return Platform.INSTANCE.getConfig().isRequireEnergy();
    }
}
