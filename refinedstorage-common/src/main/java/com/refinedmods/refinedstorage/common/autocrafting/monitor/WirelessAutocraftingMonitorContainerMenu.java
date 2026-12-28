package com.refinedmods.refinedstorage.common.autocrafting.monitor;

import com.refinedmods.refinedstorage.common.api.support.slotreference.PlayerSlotReference;
import com.refinedmods.refinedstorage.common.content.Menus;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

public class WirelessAutocraftingMonitorContainerMenu extends AbstractAutocraftingMonitorContainerMenu {
    @Nullable
    private final PlayerSlotReference playerSlotReference;

    public WirelessAutocraftingMonitorContainerMenu(final int syncId,
                                                    final Inventory playerInventory,
                                                    final AutocraftingMonitorData data) {
        super(Menus.INSTANCE.getWirelessAutocraftingMonitor(), syncId, playerInventory, data);
        this.playerSlotReference = null;
    }

    WirelessAutocraftingMonitorContainerMenu(final int syncId,
                                             final Inventory playerInventory,
                                             final AutocraftingMonitor autocraftingMonitor,
                                             final PlayerSlotReference playerSlotReference) {
        super(Menus.INSTANCE.getWirelessAutocraftingMonitor(), syncId, playerInventory.player, autocraftingMonitor);
        this.playerSlotReference = playerSlotReference;
    }

    @Override
    public boolean stillValid(final Player player) {
        return playerSlotReference == null
            || playerSlotReference.get(player).getItem() instanceof WirelessAutocraftingMonitorItem;
    }
}
