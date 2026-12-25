package com.refinedmods.refinedstorage.common.support.packet.s2c;

import com.refinedmods.refinedstorage.common.autocrafting.monitor.AbstractAutocraftingMonitorContainerMenu;
import com.refinedmods.refinedstorage.common.autocrafting.monitor.AutocraftingMonitorStatus;
import com.refinedmods.refinedstorage.common.support.packet.PacketContext;
import com.refinedmods.refinedstorage.common.util.PlatformUtil;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;

public record AutocraftingMonitorStatusPacket(AutocraftingMonitorStatus status) implements CustomPacketPayload {
    public static final Type<AutocraftingMonitorStatusPacket> PACKET_TYPE = new Type<>(
        createIdentifier("autocrafting_monitor_status")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, AutocraftingMonitorStatusPacket> STREAM_CODEC =
        StreamCodec.composite(
            PlatformUtil.enumStreamCodec(AutocraftingMonitorStatus.values()), AutocraftingMonitorStatusPacket::status,
            AutocraftingMonitorStatusPacket::new
        );

    public static void handle(final AutocraftingMonitorStatusPacket packet, final PacketContext ctx) {
        if (ctx.getPlayer().containerMenu instanceof AbstractAutocraftingMonitorContainerMenu menu) {
            menu.onStatusChanged(packet.status);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_TYPE;
    }
}
