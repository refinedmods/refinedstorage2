package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.autocrafting.Pattern;
import com.refinedmods.refinedstorage.api.autocrafting.task.ExternalPatternSinkId;
import com.refinedmods.refinedstorage.api.network.impl.node.relay.RelayComponentType;
import com.refinedmods.refinedstorage.api.network.impl.node.relay.RelayInputNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.relay.RelayNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.impl.node.relay.RelayOutputNetworkNode;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.resource.filter.FilterMode;
import com.refinedmods.refinedstorage.api.storage.AccessMode;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.networking.PlatformNetworkNodeDetailsProvider;
import com.refinedmods.refinedstorage.common.api.support.network.InWorldNetworkNodeContainer;
import com.refinedmods.refinedstorage.common.autocrafting.autocrafter.TaskPersistence;
import com.refinedmods.refinedstorage.common.content.BlockEntities;
import com.refinedmods.refinedstorage.common.content.ContentNames;
import com.refinedmods.refinedstorage.common.storage.AccessModeSettings;
import com.refinedmods.refinedstorage.common.support.AbstractDirectionalBlock;
import com.refinedmods.refinedstorage.common.support.FilterModeSettings;
import com.refinedmods.refinedstorage.common.support.FilterWithFuzzyMode;
import com.refinedmods.refinedstorage.common.support.RedstoneMode;
import com.refinedmods.refinedstorage.common.support.containermenu.NetworkNodeExtendedMenuProvider;
import com.refinedmods.refinedstorage.common.support.network.AbstractBaseNetworkNodeContainerBlockEntity;
import com.refinedmods.refinedstorage.common.support.network.PlatformNetworkNodeTypes;
import com.refinedmods.refinedstorage.common.support.resource.ResourceContainerData;
import com.refinedmods.refinedstorage.common.support.resource.ResourceContainerImpl;
import com.refinedmods.refinedstorage.common.support.tooltip.ConfigurationTooltipBuilder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.codec.StreamEncoder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsBuilderImpl.createDetailsTranslation;
import static com.refinedmods.refinedstorage.common.support.AbstractDirectionalBlock.tryExtractDirection;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;
import static java.util.Objects.requireNonNull;

public class RelayBlockEntity extends AbstractBaseNetworkNodeContainerBlockEntity<RelayInputNetworkNode>
    implements NetworkNodeExtendedMenuProvider<ResourceContainerData>, PlatformNetworkNodeDetailsProvider {
    private static final String TAG_PASS_THROUGH = "passthrough";
    private static final String TAG_PASS_ENERGY = "passenergy";
    private static final String TAG_PASS_SECURITY = "passsecurity";
    private static final String TAG_PASS_STORAGE = "passstorage";
    private static final String TAG_PASS_AUTOCRAFTING = "passautocrafting";
    private static final String TAG_FILTER_MODE = "fim";
    private static final String TAG_ACCESS_MODE = "am";
    private static final String TAG_INSERT_PRIORITY = "pri";
    private static final String TAG_EXTRACT_PRIORITY = "epri";
    private static final String TAG_ID = "auid";

    private final FilterWithFuzzyMode filter;
    private final RelayOutputNetworkNode outputNode;

    private boolean passThrough = true;
    private FilterMode filterMode = FilterMode.BLOCK;
    private AccessMode accessMode = AccessMode.INSERT_EXTRACT;
    private int insertPriority = 0;
    private int extractPriority = 0;
    @Nullable
    private ExternalPatternSinkId id;

    public RelayBlockEntity(final BlockPos pos, final BlockState state) {
        super(BlockEntities.INSTANCE.getRelay(), pos, state, new RelayInputNetworkNode(
            PlatformNetworkNodeTypes.RELAY,
            Platform.INSTANCE.getConfig().getRelay().getInputNetworkEnergyUsage()
        ));
        this.outputNode = new RelayOutputNetworkNode(
            Platform.INSTANCE.getConfig().getRelay().getOutputNetworkEnergyUsage()
        );
        this.outputNode.setTaskContainerListener(this::setChanged);
        this.mainNetworkNode.setOutputNode(outputNode);
        this.filter = FilterWithFuzzyMode.createAndListenForUniqueFilters(
            ResourceContainerImpl.createForFilter(),
            this::setChanged,
            this::setFilters
        );
        this.mainNetworkNode.setFilterNormalizer(filter.createNormalizer());
        this.containers.addContainer(
            RefinedStorageApi.INSTANCE.createNetworkNodeContainer(this, outputNode)
                .name("output")
                .connectionStrategy(new RelayOutputConnectionStrategy(this))
                .build()
        );
        setRedstoneMode(RedstoneMode.LOW);
    }

    @Override
    public void doWork() {
        super.doWork();
        ticker.tick(outputNode);
    }

    boolean isFuzzyMode() {
        return filter.isFuzzyMode();
    }

    void setFuzzyMode(final boolean fuzzyMode) {
        final boolean wasActive = mainNetworkNode.isActive();
        // Updating fuzzy mode will call the filter's listener as the normalizer will yield different outputs.
        // However, when updating a filter the storage resets and "self-removes". If the normalizer yields different
        // outputs too early, the self-remove operation will partially fail as the expected resources will be different.
        // Therefore, we need to deactivate the node, update the fuzzy mode, and then reinitialize the node (ugly hack).
        mainNetworkNode.setActive(false);
        filter.setFuzzyMode(fuzzyMode);
        mainNetworkNode.setActive(wasActive);
    }

    void setFilters(final Set<ResourceKey> filters) {
        mainNetworkNode.setFilters(filters);
        setChanged();
    }

    int getInsertPriority() {
        return insertPriority;
    }

    void setInsertPriority(final int insertPriority) {
        this.insertPriority = insertPriority;
        this.mainNetworkNode.setInsertPriority(insertPriority);
        setChanged();
    }

    int getExtractPriority() {
        return extractPriority;
    }

    void setExtractPriority(final int extractPriority) {
        this.extractPriority = extractPriority;
        this.mainNetworkNode.setExtractPriority(extractPriority);
        setChanged();
    }

    AccessMode getAccessMode() {
        return accessMode;
    }

    void setAccessMode(final AccessMode accessMode) {
        this.accessMode = accessMode;
        mainNetworkNode.setAccessMode(accessMode);
        setChanged();
    }

    FilterMode getFilterMode() {
        return filterMode;
    }

    void setFilterMode(final FilterMode filterMode) {
        this.filterMode = filterMode;
        mainNetworkNode.setFilterMode(filterMode);
        setChanged();
    }

    boolean isPassEnergy() {
        return mainNetworkNode.hasComponentType(RelayComponentType.ENERGY);
    }

    void setPassEnergy(final boolean passEnergy) {
        mainNetworkNode.updateComponentType(RelayComponentType.ENERGY, passEnergy);
        setChanged();
    }

    boolean isPassStorage() {
        return mainNetworkNode.hasComponentType(RelayComponentType.STORAGE);
    }

    void setPassStorage(final boolean passStorage) {
        mainNetworkNode.updateComponentType(RelayComponentType.STORAGE, passStorage);
        setChanged();
    }

    boolean isPassSecurity() {
        return mainNetworkNode.hasComponentType(RelayComponentType.SECURITY);
    }

    void setPassSecurity(final boolean passSecurity) {
        mainNetworkNode.updateComponentType(RelayComponentType.SECURITY, passSecurity);
        setChanged();
    }

    boolean isPassAutocrafting() {
        return mainNetworkNode.hasComponentType(RelayComponentType.AUTOCRAFTING);
    }

    void setPassAutocrafting(final boolean passAutocrafting) {
        mainNetworkNode.updateComponentType(RelayComponentType.AUTOCRAFTING, passAutocrafting);
        setChanged();
    }

    boolean isPassThrough() {
        return passThrough;
    }

    void setPassThrough(final boolean passThrough) {
        this.passThrough = passThrough;
        this.mainNetworkNode.setComponentTypes(Set.of());
        setChanged();
        containers.update(level);
    }

    boolean isActiveInternal() {
        return mainNetworkNode.isActive();
    }

    Direction getDirectionInternal() {
        return requireNonNull(tryExtractDirection(getBlockState()));
    }

    @Override
    protected void activenessChanged(final boolean newActive) {
        super.activenessChanged(newActive);
        outputNode.setActive(newActive);
        containers.update(level);
    }

    @Override
    public NetworkNodeDetails wrap(final NetworkNodeDetails details) {
        if (!(details instanceof RelayNetworkNodeDetails relayDetails)) {
            return details;
        }
        final NetworkNodeDetailsBuilderImpl builder = new NetworkNodeDetailsBuilderImpl()
            .property("relay.pass_through", passThrough);
        if (passThrough) {
            addPassThroughDetails(builder, relayDetails.isActive());
        } else {
            addComponentDetails(builder, relayDetails);
        }
        return builder.build(details);
    }

    private void addPassThroughDetails(final NetworkNodeDetailsBuilderImpl builder, final boolean active) {
        builder.indented(indented -> indented.property("relay.passing_through", active));
    }

    private void addComponentDetails(final NetworkNodeDetailsBuilderImpl builder,
                                     final RelayNetworkNodeDetails details) {
        final boolean active = details.isActive();
        if (RefinedStorageApi.INSTANCE.isEnergyRequired()) {
            component(builder, "energy", isPassEnergy(), active);
            if (isPassEnergy() && active) {
                builder.indented(indented -> indented.energy(details.getEnergyStored(), details.getEnergyCapacity()));
            }
        }
        component(builder, "security", isPassSecurity(), active);
        if (isPassStorage() || isPassAutocrafting()) {
            builder.filters(filterMode, filter);
        }
        addStorageDetails(builder, details);
        addAutocraftingDetails(builder, details);
    }

    private void addStorageDetails(final NetworkNodeDetailsBuilderImpl builder,
                                   final RelayNetworkNodeDetails details) {
        component(builder, "storage", isPassStorage(), details.isActive());
        if (!isPassStorage()) {
            return;
        }
        builder.indented(indented -> {
            indented.accessModeAndPriority(accessMode, insertPriority, extractPriority);
            if (details.isActive()) {
                indented.text(createDetailsTranslation("relay.exposed_resources"))
                    .storageContents(details.getExposedStored(), details.getExposedResources());
            }
        });
    }

    private void addAutocraftingDetails(final NetworkNodeDetailsBuilderImpl builder,
                                        final RelayNetworkNodeDetails details) {
        component(builder, "autocrafting", isPassAutocrafting(), details.isActive());
        if (isPassAutocrafting() && details.isActive()) {
            final List<Pattern> patterns = details.getExposedPatterns();
            builder.indented(indented -> indented.property("relay.exposed_patterns", patterns.size())
                .resources(getPatternOutputs(patterns)));
        }
    }

    private static void component(final NetworkNodeDetailsBuilderImpl builder,
                                  final String name,
                                  final boolean enabled,
                                  final boolean active) {
        final String status;
        if (!enabled) {
            status = "not_passed";
        } else if (active) {
            status = "passed";
        } else {
            status = "inactive";
        }
        builder.text(
            createDetailsTranslation("relay." + name),
            createDetailsTranslation("relay." + status)
        );
    }

    private static List<Optional<ResourceKey>> getPatternOutputs(final List<Pattern> patterns) {
        return patterns.stream()
            .flatMap(pattern -> pattern.layout().outputs().stream().findFirst().stream())
            .map(ResourceAmount::resource)
            .distinct()
            .map(Optional::of)
            .toList();
    }

    @Override
    protected InWorldNetworkNodeContainer createMainContainer(final RelayInputNetworkNode networkNode) {
        return RefinedStorageApi.INSTANCE.createNetworkNodeContainer(this, networkNode)
            .name("input")
            .connectionStrategy(new RelayInputConnectionStrategy(this))
            .build();
    }

    @Override
    public ResourceContainerData getMenuData() {
        return ResourceContainerData.of(filter.getFilterContainer());
    }

    @Override
    public StreamEncoder<RegistryFriendlyByteBuf, ResourceContainerData> getMenuCodec() {
        return ResourceContainerData.STREAM_CODEC;
    }

    @Override
    public Component getName() {
        return overrideName(ContentNames.RELAY);
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(final int syncId, final Inventory inventory, final Player player) {
        return new RelayContainerMenu(syncId, player, this, filter.getFilterContainer());
    }

    @Override
    protected void initialize(final ServerLevel level, final Direction direction) {
        super.initialize(level, direction);
        if (id == null) {
            this.id = ExternalPatternSinkId.create();
            this.mainNetworkNode.setId(id);
        }
    }

    @Override
    public void saveAdditional(final ValueOutput output) {
        super.saveAdditional(output);
        if (id != null) {
            output.store(TAG_ID, UUIDUtil.CODEC, id.id());
        }
        TaskPersistence.save(output, outputNode.getTasks());
    }

    @Override
    public void loadAdditional(final ValueInput input) {
        this.id = new ExternalPatternSinkId(input.read(TAG_ID, UUIDUtil.CODEC).orElseGet(UUID::randomUUID));
        this.mainNetworkNode.setId(id);
        TaskPersistence.load(input, outputNode::addTask);
        super.loadAdditional(input);
    }

    @Override
    public void writeConfiguration(final ValueOutput output) {
        super.writeConfiguration(output);
        filter.store(output);
        output.putInt(TAG_FILTER_MODE, FilterModeSettings.getFilterMode(filterMode));
        output.putBoolean(TAG_PASS_THROUGH, passThrough);
        output.putBoolean(TAG_PASS_ENERGY, mainNetworkNode.hasComponentType(RelayComponentType.ENERGY));
        output.putBoolean(TAG_PASS_STORAGE, mainNetworkNode.hasComponentType(RelayComponentType.STORAGE));
        output.putBoolean(TAG_PASS_SECURITY, mainNetworkNode.hasComponentType(RelayComponentType.SECURITY));
        output.putBoolean(TAG_PASS_AUTOCRAFTING, mainNetworkNode.hasComponentType(RelayComponentType.AUTOCRAFTING));
        output.putInt(TAG_ACCESS_MODE, AccessModeSettings.getAccessMode(accessMode));
        output.putInt(TAG_INSERT_PRIORITY, insertPriority);
        output.putInt(TAG_EXTRACT_PRIORITY, extractPriority);
    }

    @Override
    public void readConfiguration(final ValueInput input) {
        super.readConfiguration(input);
        filter.read(input);
        filterMode = input.getInt(TAG_FILTER_MODE).map(FilterModeSettings::getFilterMode).orElse(FilterMode.BLOCK);
        mainNetworkNode.setFilterMode(filterMode);
        passThrough = input.getBooleanOr(TAG_PASS_THROUGH, false);
        mainNetworkNode.setComponentTypes(getComponentTypes(input));
        accessMode = input.getInt(TAG_ACCESS_MODE).map(AccessModeSettings::getAccessMode)
            .orElse(AccessMode.INSERT_EXTRACT);
        mainNetworkNode.setAccessMode(accessMode);
        insertPriority = input.getIntOr(TAG_INSERT_PRIORITY, 0);
        mainNetworkNode.setInsertPriority(insertPriority);
        extractPriority = input.getIntOr(TAG_EXTRACT_PRIORITY, 0);
        mainNetworkNode.setExtractPriority(extractPriority);
    }

    static void addConfigurationToTooltip(final ValueInput input, final ConfigurationTooltipBuilder builder) {
        addRedstoneModeToTooltip(input, builder);
        if (input.getBooleanOr(TAG_PASS_THROUGH, true)) {
            return;
        }
        builder.text(createTranslation("misc", "configuration.relay.pass_through_off"));
        final List<Component> passed = new ArrayList<>();
        addPassedComponentType(input, TAG_PASS_ENERGY, "energy", passed);
        addPassedComponentType(input, TAG_PASS_STORAGE, "storage", passed);
        addPassedComponentType(input, TAG_PASS_SECURITY, "security", passed);
        addPassedComponentType(input, TAG_PASS_AUTOCRAFTING, "autocrafting", passed);
        if (!passed.isEmpty()) {
            builder.text(createTranslation("misc", "configuration.relay.passes",
                ComponentUtils.formatList(passed, Component.literal(", "))));
        }
        builder.filterMode(FilterModeSettings.getFilterMode(input.getIntOr(TAG_FILTER_MODE, 0)));
        FilterWithFuzzyMode.addToTooltip(input, builder);
        input.getInt(TAG_ACCESS_MODE).map(AccessModeSettings::getAccessMode).ifPresent(builder::accessMode);
        builder.priority(input.getIntOr(TAG_INSERT_PRIORITY, 0), input.getIntOr(TAG_EXTRACT_PRIORITY, 0));
    }

    private static void addPassedComponentType(final ValueInput input,
                                               final String tag,
                                               final String name,
                                               final List<Component> passed) {
        if (input.getBooleanOr(tag, false)) {
            passed.add(createDetailsTranslation("relay." + name));
        }
    }

    private Set<RelayComponentType<?>> getComponentTypes(final ValueInput input) {
        final Set<RelayComponentType<?>> types = new HashSet<>();
        if (input.getBooleanOr(TAG_PASS_ENERGY, false)) {
            types.add(RelayComponentType.ENERGY);
        }
        if (input.getBooleanOr(TAG_PASS_SECURITY, false)) {
            types.add(RelayComponentType.SECURITY);
        }
        if (input.getBooleanOr(TAG_PASS_STORAGE, false)) {
            types.add(RelayComponentType.STORAGE);
        }
        if (input.getBooleanOr(TAG_PASS_AUTOCRAFTING, false)) {
            types.add(RelayComponentType.AUTOCRAFTING);
        }
        return types;
    }

    @Override
    protected boolean doesBlockStateChangeWarrantNetworkNodeUpdate(final BlockState oldBlockState,
                                                                   final BlockState newBlockState) {
        return AbstractDirectionalBlock.didDirectionChange(oldBlockState, newBlockState);
    }
}
