package com.refinedmods.refinedstorage.common.detector;

import com.refinedmods.refinedstorage.api.network.impl.node.detector.DetectorAmountStrategy;
import com.refinedmods.refinedstorage.api.network.impl.node.detector.DetectorAmountStrategyImpl;
import com.refinedmods.refinedstorage.api.network.impl.node.detector.DetectorMode;
import com.refinedmods.refinedstorage.api.network.impl.node.detector.DetectorNetworkNode;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.networking.PlatformNetworkNodeDetailsProvider;
import com.refinedmods.refinedstorage.common.api.support.network.InWorldNetworkNodeContainer;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceContainer;
import com.refinedmods.refinedstorage.common.content.BlockEntities;
import com.refinedmods.refinedstorage.common.content.ContentNames;
import com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsBuilderImpl;
import com.refinedmods.refinedstorage.common.support.AbstractDirectionalBlock;
import com.refinedmods.refinedstorage.common.support.FilterWithFuzzyMode;
import com.refinedmods.refinedstorage.common.support.containermenu.NetworkNodeExtendedMenuProvider;
import com.refinedmods.refinedstorage.common.support.containermenu.SingleAmountData;
import com.refinedmods.refinedstorage.common.support.network.AbstractBaseNetworkNodeContainerBlockEntity;
import com.refinedmods.refinedstorage.common.support.network.PlatformNetworkNodeTypes;
import com.refinedmods.refinedstorage.common.support.resource.ResourceContainerData;
import com.refinedmods.refinedstorage.common.support.resource.ResourceContainerImpl;
import com.refinedmods.refinedstorage.common.support.tooltip.ConfigurationTooltipBuilder;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamEncoder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsBuilderImpl.createDetailsTranslation;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.format;

public class DetectorBlockEntity extends AbstractBaseNetworkNodeContainerBlockEntity<DetectorNetworkNode>
    implements NetworkNodeExtendedMenuProvider<SingleAmountData>, PlatformNetworkNodeDetailsProvider {
    private static final Logger LOGGER = LoggerFactory.getLogger(DetectorBlockEntity.class);
    private static final int POWERED_CHANGE_STABILITY_TICKS = 20;

    private static final String TAG_AMOUNT = "amount";
    private static final String TAG_MODE = "mode";

    private final FilterWithFuzzyMode filter;
    private int poweredChangeTicks;

    private double amount;

    public DetectorBlockEntity(final BlockPos pos, final BlockState state) {
        super(BlockEntities.INSTANCE.getDetector(), pos, state, new DetectorNetworkNode(
            PlatformNetworkNodeTypes.DETECTOR,
            Platform.INSTANCE.getConfig().getDetector().getEnergyUsage()
        ));
        final ResourceContainer resourceContainer = ResourceContainerImpl.createForFilter(1);
        this.filter = FilterWithFuzzyMode.createAndListenForFilters(
            resourceContainer,
            this::setChanged,
            filters -> {
                propagateAmount();
                mainNetworkNode.setConfiguredResource(filters.isEmpty() ? null : filters.getFirst());
            }
        );
        initialize();
    }

    @Override
    protected InWorldNetworkNodeContainer createMainContainer(final DetectorNetworkNode networkNode) {
        return RefinedStorageApi.INSTANCE.createNetworkNodeContainer(this, networkNode)
            .connectionStrategy(new DetectorConnectionStrategy(this::getBlockState, getBlockPos()))
            .build();
    }

    @Override
    public void writeConfiguration(final ValueOutput output) {
        super.writeConfiguration(output);
        filter.store(output);
        output.putDouble(TAG_AMOUNT, amount);
        output.putInt(TAG_MODE, DetectorModeSettings.getDetectorMode(mainNetworkNode.getMode()));
    }

    @Override
    public void readConfiguration(final ValueInput input) {
        super.readConfiguration(input);
        filter.read(input);
        this.amount = input.getDoubleOr(TAG_AMOUNT, 0);
        input.getInt(TAG_MODE).map(DetectorModeSettings::getDetectorMode).ifPresent(mainNetworkNode::setMode);
        initialize();
        propagateAmount();
    }

    void setAmount(final double amount) {
        this.amount = amount;
        propagateAmount();
        setChanged();
    }

    private void propagateAmount() {
        final PlatformResourceKey configuredResource = filter.getFilterContainer().getResource(0);
        final long normalizedAmount = configuredResource == null
            ? (long) amount
            : configuredResource.getResourceType().normalizeAmount(amount);
        LOGGER.debug("Updating detector amount of {} normalized as {}", amount, normalizedAmount);
        mainNetworkNode.setAmount(normalizedAmount);
    }

    void setConfiguredResource(final ResourceKey configuredResource) {
        mainNetworkNode.setConfiguredResource(configuredResource);
    }

    boolean isFuzzyMode() {
        return filter.isFuzzyMode();
    }

    void setFuzzyMode(final boolean fuzzyMode) {
        filter.setFuzzyMode(fuzzyMode);
        initialize();
    }

    void setMode(final DetectorMode mode) {
        mainNetworkNode.setMode(mode);
        setChanged();
    }

    DetectorMode getMode() {
        return mainNetworkNode.getMode();
    }

    private void initialize() {
        final DetectorAmountStrategy defaultStrategy = new DetectorAmountStrategyImpl();
        final DetectorAmountStrategy strategy = isFuzzyMode()
            ? new FuzzyDetectorAmountStrategy(defaultStrategy)
            : defaultStrategy;
        mainNetworkNode.setAmountStrategy(strategy);
    }

    @Override
    public NetworkNodeDetails wrap(final NetworkNodeDetails details) {
        return new NetworkNodeDetailsBuilderImpl()
            .filters(null, filter)
            .property("detector.mode", createDetailsTranslation(
                "detector.mode." + getMode().name().toLowerCase(Locale.ROOT)
            ))
            .property("detector.amount", formatAmount())
            .property("detector.powered", Boolean.TRUE.equals(getBlockState().getValue(DetectorBlock.POWERED)))
            .build(details);
    }

    private String formatAmount() {
        return formatAmount(amount);
    }

    private static String formatAmount(final double amount) {
        if (amount == Math.floor(amount) && !Double.isInfinite(amount)) {
            return format((long) amount);
        }
        return BigDecimal.valueOf(amount).stripTrailingZeros().toPlainString();
    }

    static void addConfigurationToTooltip(final ValueInput input, final ConfigurationTooltipBuilder builder) {
        final DetectorMode mode = DetectorModeSettings.getDetectorMode(
            input.getIntOr(TAG_MODE, DetectorModeSettings.getDetectorMode(DetectorMode.EQUAL))
        );
        builder.text(createTranslation("misc", "configuration.detector.mode", createDetailsTranslation(
            "detector.mode." + mode.name().toLowerCase(Locale.ROOT)
        )));
        builder.text(createTranslation("misc", "configuration.detector.amount",
            formatAmount(input.getDoubleOr(TAG_AMOUNT, 0))));
        FilterWithFuzzyMode.addToTooltip(input, builder);
    }

    @Override
    public SingleAmountData getMenuData() {
        return new SingleAmountData(
            Optional.empty(),
            amount,
            ResourceContainerData.of(filter.getFilterContainer())
        );
    }

    @Override
    public StreamEncoder<RegistryFriendlyByteBuf, SingleAmountData> getMenuCodec() {
        return SingleAmountData.STREAM_CODEC;
    }

    @Override
    public Component getName() {
        return overrideName(ContentNames.DETECTOR);
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(final int syncId, final Inventory inventory, final Player player) {
        return new DetectorContainerMenu(syncId, player, this, filter.getFilterContainer());
    }

    @Override
    public void updateActiveness(final BlockState state, @Nullable final BooleanProperty activenessProperty) {
        super.updateActiveness(state, activenessProperty);
        if (level == null) {
            return;
        }
        final boolean powered = mainNetworkNode.isActive() && mainNetworkNode.isActivated();
        if (Objects.equals(state.getValue(DetectorBlock.POWERED), powered)) {
            // The computed value matches the current output, so there is no pending change.
            poweredChangeTicks = 0;
            return;
        }
        // Only propagate the change once it has been stable for a while. Network state is transient while nodes
        // are still being activated by their own block entity tickers (chunk loading, network merges/splits),
        // so committing a change immediately would emit spurious redstone pulses.
        if (++poweredChangeTicks >= POWERED_CHANGE_STABILITY_TICKS) {
            poweredChangeTicks = 0;
            level.setBlockAndUpdate(getBlockPos(), state.setValue(DetectorBlock.POWERED, powered));
            mainNetworkNode.onActivatedChanged(powered);
        }
    }

    @Override
    protected boolean doesBlockStateChangeWarrantNetworkNodeUpdate(final BlockState oldBlockState,
                                                                   final BlockState newBlockState) {
        return AbstractDirectionalBlock.didDirectionChange(oldBlockState, newBlockState);
    }

    @Override
    protected boolean hasRedstoneMode() {
        return false;
    }
}
