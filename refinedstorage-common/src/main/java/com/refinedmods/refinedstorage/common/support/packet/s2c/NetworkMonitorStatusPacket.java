package com.refinedmods.refinedstorage.common.support.packet.s2c;

import com.refinedmods.refinedstorage.common.networking.NetworkMonitorContainerMenu;
import com.refinedmods.refinedstorage.common.networking.NetworkMonitorStatus;
import com.refinedmods.refinedstorage.common.support.packet.PacketContext;
import com.refinedmods.refinedstorage.common.util.PlatformUtil;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;

public record NetworkMonitorStatusPacket(NetworkMonitorStatus status) implements CustomPacketPayload {
    public static final Type<NetworkMonitorStatusPacket> PACKET_TYPE =
        new Type<>(createIdentifier("network_monitor_status"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NetworkMonitorStatusPacket> STREAM_CODEC =
        StreamCodec.composite(
            PlatformUtil.enumStreamCodec(NetworkMonitorStatus.values()), NetworkMonitorStatusPacket::status,
            NetworkMonitorStatusPacket::new
        );

    public static void handle(final NetworkMonitorStatusPacket packet, final PacketContext ctx) {
        if (ctx.getPlayer().containerMenu instanceof NetworkMonitorContainerMenu menu) {
            menu.onStatusChanged(packet.status);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_TYPE;
    }
}
