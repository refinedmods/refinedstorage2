package com.refinedmods.refinedstorage.common.autocrafting.monitor;

import com.refinedmods.refinedstorage.common.api.support.slotreference.SlotReference;
import com.refinedmods.refinedstorage.common.support.containermenu.ExtendedMenuProvider;

import javax.annotation.Nullable;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamEncoder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

class WirelessAutocraftingMonitorExtendedMenuProvider implements ExtendedMenuProvider<AutocraftingMonitorData> {
    private final Component name;
    private final AutocraftingMonitor autocraftingMonitor;
    private final SlotReference slotReference;

    WirelessAutocraftingMonitorExtendedMenuProvider(final Component name,
                                                    final AutocraftingMonitor autocraftingMonitor,
                                                    final SlotReference slotReference) {
        this.name = name;
        this.autocraftingMonitor = autocraftingMonitor;
        this.slotReference = slotReference;
    }

    @Override
    public AutocraftingMonitorData getMenuData() {
        return new AutocraftingMonitorData(
            autocraftingMonitor.getStatuses(),
            autocraftingMonitor.getStatus()
        );
    }

    @Override
    public StreamEncoder<RegistryFriendlyByteBuf, AutocraftingMonitorData> getMenuCodec() {
        return AutocraftingMonitorData.STREAM_CODEC;
    }

    @Override
    public Component getDisplayName() {
        return name;
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(final int syncId, final Inventory inventory, final Player player) {
        return new WirelessAutocraftingMonitorContainerMenu(
            syncId,
            inventory,
            autocraftingMonitor,
            slotReference
        );
    }
}
