package com.refinedmods.refinedstorage.common.autocrafting.monitor;

import com.refinedmods.refinedstorage.common.api.support.slotreference.SlotReference;
import com.refinedmods.refinedstorage.common.content.Menus;

import javax.annotation.Nullable;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;

public class WirelessAutocraftingMonitorContainerMenu extends AbstractAutocraftingMonitorContainerMenu {
    @Nullable
    private final SlotReference slotReference;

    public WirelessAutocraftingMonitorContainerMenu(final int syncId,
                                                    final Inventory playerInventory,
                                                    final AutocraftingMonitorData data) {
        super(Menus.INSTANCE.getWirelessAutocraftingMonitor(), syncId, playerInventory, data);
        this.slotReference = null;
    }

    WirelessAutocraftingMonitorContainerMenu(final int syncId,
                                             final Inventory playerInventory,
                                             final AutocraftingMonitor autocraftingMonitor,
                                             final SlotReference slotReference) {
        super(Menus.INSTANCE.getWirelessAutocraftingMonitor(), syncId, playerInventory.player, autocraftingMonitor);
        this.slotReference = slotReference;
    }

    @Override
    public boolean stillValid(final Player player) {
        return slotReference == null || slotReference.resolve(player)
            .map(stack -> stack.getItem() instanceof WirelessAutocraftingMonitorItem)
            .orElse(false);
    }
}
