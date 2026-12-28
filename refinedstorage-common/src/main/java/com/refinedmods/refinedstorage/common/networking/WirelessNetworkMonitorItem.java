package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.energy.EnergyStorage;
import com.refinedmods.refinedstorage.api.network.impl.energy.EnergyStorageImpl;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.security.SecurityHelper;
import com.refinedmods.refinedstorage.common.api.support.energy.AbstractNetworkEnergyItem;
import com.refinedmods.refinedstorage.common.api.support.energy.EnergyItemContext;
import com.refinedmods.refinedstorage.common.api.support.network.item.NetworkItemContext;
import com.refinedmods.refinedstorage.common.api.support.slotreference.PlayerSlotReference;
import com.refinedmods.refinedstorage.common.content.ContentIds;
import com.refinedmods.refinedstorage.common.content.ContentNames;
import com.refinedmods.refinedstorage.common.security.BuiltinPermission;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import static java.util.Objects.requireNonNullElse;

public class WirelessNetworkMonitorItem extends AbstractNetworkEnergyItem {
    private final boolean creative;

    public WirelessNetworkMonitorItem(final boolean creative) {
        super(
            new Item.Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM, creative
                ? ContentIds.CREATIVE_WIRELESS_NETWORK_MONITOR : ContentIds.WIRELESS_NETWORK_MONITOR)),
            RefinedStorageApi.INSTANCE.getEnergyItemHelper(),
            RefinedStorageApi.INSTANCE.getNetworkItemHelper()
        );
        this.creative = creative;
    }

    public static EnergyStorage createEnergyStorage(final ItemStack stack, final EnergyItemContext context) {
        final EnergyStorage energyStorage = new EnergyStorageImpl(
            Math.clamp(Platform.INSTANCE.getConfig().getWirelessNetworkMonitor().getEnergyCapacity(), 1,
                Long.MAX_VALUE)
        );
        return RefinedStorageApi.INSTANCE.createItemEnergyStorage(energyStorage, stack, context);
    }

    @Override
    protected void use(@Nullable final Component name,
                       final ServerPlayer player,
                       final PlayerSlotReference playerSlotReference,
                       final NetworkItemContext context) {
        final Network network = context.resolveNetwork().orElse(null);
        if (network != null && !SecurityHelper.isAllowed(player, BuiltinPermission.OPEN, network)) {
            RefinedStorageApi.INSTANCE.sendNoPermissionToOpenMessage(player, ContentNames.WIRELESS_NETWORK_MONITOR);
            return;
        }
        context.drainEnergy(Platform.INSTANCE.getConfig().getWirelessNetworkMonitor().getOpenEnergyUsage());
        final WirelessNetworkMonitor networkMonitor = new WirelessNetworkMonitor(network, context, playerSlotReference);
        final Component correctedName = requireNonNullElse(
            name,
            creative ? ContentNames.CREATIVE_WIRELESS_NETWORK_MONITOR : ContentNames.WIRELESS_NETWORK_MONITOR
        );
        final var provider = new WirelessNetworkMonitorExtendedMenuProvider(correctedName, networkMonitor);
        Platform.INSTANCE.getMenuOpener().openMenu(player, provider);
    }
}
