package com.refinedmods.refinedstorage.common.support.packet.s2c;

import com.refinedmods.refinedstorage.common.networking.NetworkMonitorContainerMenu;
import com.refinedmods.refinedstorage.common.support.packet.PacketContext;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;

public record NetworkMonitorDetailsEnergyUpdatePacket(long stored, long capacity) implements CustomPacketPayload {
    public static final Type<NetworkMonitorDetailsEnergyUpdatePacket> PACKET_TYPE = new Type<>(
        createIdentifier("network_monitor_details_energy_update")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, NetworkMonitorDetailsEnergyUpdatePacket> STREAM_CODEC =
        StreamCodec.composite(
            ByteBufCodecs.LONG, NetworkMonitorDetailsEnergyUpdatePacket::stored,
            ByteBufCodecs.LONG, NetworkMonitorDetailsEnergyUpdatePacket::capacity,
            NetworkMonitorDetailsEnergyUpdatePacket::new
        );

    public static void handle(final NetworkMonitorDetailsEnergyUpdatePacket packet, final PacketContext ctx) {
        if (ctx.getPlayer().containerMenu instanceof NetworkMonitorContainerMenu networkMonitor) {
            networkMonitor.updateEnergy(packet.stored, packet.capacity);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_TYPE;
    }
}
