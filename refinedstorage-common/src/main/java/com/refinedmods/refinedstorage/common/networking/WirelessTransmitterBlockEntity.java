package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.impl.node.ConfigurableEnergyNetworkNode;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.networking.PlatformNetworkNodeDetailsProvider;
import com.refinedmods.refinedstorage.common.api.support.network.InWorldNetworkNodeContainer;
import com.refinedmods.refinedstorage.common.content.BlockEntities;
import com.refinedmods.refinedstorage.common.content.ContentNames;
import com.refinedmods.refinedstorage.common.support.AbstractDirectionalBlock;
import com.refinedmods.refinedstorage.common.support.containermenu.NetworkNodeExtendedMenuProvider;
import com.refinedmods.refinedstorage.common.support.network.AbstractBaseNetworkNodeContainerBlockEntity;
import com.refinedmods.refinedstorage.common.support.network.PlatformNetworkNodeTypes;
import com.refinedmods.refinedstorage.common.support.tooltip.ConfigurationTooltipBuilder;
import com.refinedmods.refinedstorage.common.upgrade.UpgradeContainer;
import com.refinedmods.refinedstorage.common.upgrade.UpgradeDestinations;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamEncoder;
import net.minecraft.world.Clearable;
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

public class WirelessTransmitterBlockEntity
    extends AbstractBaseNetworkNodeContainerBlockEntity<ConfigurableEnergyNetworkNode>
    implements Clearable, NetworkNodeExtendedMenuProvider<WirelessTransmitterData>, PlatformNetworkNodeDetailsProvider {
    private static final String TAG_UPGRADES = "upgr";

    private final UpgradeContainer upgradeContainer;

    public WirelessTransmitterBlockEntity(final BlockPos pos, final BlockState state) {
        super(BlockEntities.INSTANCE.getWirelessTransmitter(), pos, state, new ConfigurableEnergyNetworkNode(
            PlatformNetworkNodeTypes.WIRELESS_TRANSMITTER,
            Platform.INSTANCE.getConfig().getWirelessTransmitter().getEnergyUsage()
        ));
        this.upgradeContainer = new UpgradeContainer(
            UpgradeDestinations.WIRELESS_TRANSMITTER,
            (_, upgradeEnergyUsage) -> {
                final long baseUsage = Platform.INSTANCE.getConfig().getWirelessTransmitter().getEnergyUsage();
                mainNetworkNode.setEnergyUsage(baseUsage + upgradeEnergyUsage);
            },
            this::setChanged
        );
    }

    @Override
    protected InWorldNetworkNodeContainer createMainContainer(final ConfigurableEnergyNetworkNode networkNode) {
        return new WirelessTransmitterNetworkNodeContainer(
            this,
            networkNode,
            "main",
            new WirelessTransmitterConnectionStrategy(this::getBlockState, getBlockPos())
        );
    }

    @Override
    public void saveAdditional(final ValueOutput output) {
        super.saveAdditional(output);
        output.store(TAG_UPGRADES, ItemContainerContents.CODEC,
            ItemContainerContents.fromItems(upgradeContainer.getItems()));
    }

    @Override
    public void loadAdditional(final ValueInput input) {
        input.read(TAG_UPGRADES, ItemContainerContents.CODEC).ifPresent(upgradeContainer::load);
        super.loadAdditional(input);
    }

    @Override
    public List<ItemStack> getUpgrades() {
        return upgradeContainer.getUpgrades();
    }

    @Override
    public boolean addUpgrade(final ItemStack upgradeStack) {
        return upgradeContainer.addUpgrade(upgradeStack);
    }

    @Override
    public Component getName() {
        return overrideName(ContentNames.WIRELESS_TRANSMITTER);
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(final int syncId, final Inventory inventory, final Player player) {
        return new WirelessTransmitterContainerMenu(syncId, inventory, this, upgradeContainer);
    }

    @Override
    public NetworkNodeDetails wrap(final NetworkNodeDetails details) {
        return new NetworkNodeDetailsBuilderImpl()
            .property("wireless_transmitter.range", getRange())
            .upgrades(upgradeContainer)
            .build(details);
    }

    @Override
    public WirelessTransmitterData getMenuData() {
        return new WirelessTransmitterData(getRange(), isActive());
    }

    @Override
    public StreamEncoder<RegistryFriendlyByteBuf, WirelessTransmitterData> getMenuCodec() {
        return WirelessTransmitterData.STREAM_CODEC;
    }

    static void addConfigurationToTooltip(final ValueInput input, final ConfigurationTooltipBuilder builder) {
        addRedstoneModeToTooltip(input, builder);
        input.read(TAG_UPGRADES, ItemContainerContents.CODEC).ifPresent(builder::upgrades);
    }

    int getRange() {
        return RefinedStorageApi.INSTANCE.getWirelessTransmitterRangeModifier().modifyRange(upgradeContainer, 0);
    }

    @Override
    public void preRemoveSideEffects(final BlockPos pos, final BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null) {
            Containers.dropContents(level, pos, upgradeContainer.getDrops());
        }
    }

    @Override
    public final void clearContent() {
        upgradeContainer.clearContent();
    }

    @Override
    protected boolean doesBlockStateChangeWarrantNetworkNodeUpdate(final BlockState oldBlockState,
                                                                   final BlockState newBlockState) {
        return AbstractDirectionalBlock.didDirectionChange(oldBlockState, newBlockState);
    }

    boolean isActive() {
        return mainNetworkNode.isActive();
    }
}
