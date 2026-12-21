package com.refinedmods.refinedstorage.common.support.packet.s2c;

import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeId;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.common.networking.NetworkMonitorContainerMenu;
import com.refinedmods.refinedstorage.common.networking.PlatformNetworkNodeDetails;
import com.refinedmods.refinedstorage.common.support.packet.PacketContext;

import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;

public record NetworkMonitorDetailsUpdatePacket(Optional<UUID> deviceId, NetworkNodeDetails details)
    implements CustomPacketPayload {
    public static final Type<NetworkMonitorDetailsUpdatePacket> PACKET_TYPE = new Type<>(
        createIdentifier("network_monitor_details_update")
    );

    private static final StreamCodec<RegistryFriendlyByteBuf, Optional<UUID>> DEVICE_ID_STREAM_CODEC =
        ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC);

    private static final StreamCodec<RegistryFriendlyByteBuf, NetworkNodeDetails> BASE_DETAILS_STREAM_CODEC =
        StreamCodec.composite(
            ByteBufCodecs.LONG, NetworkNodeDetails::getEnergyUsage,
            ByteBufCodecs.BOOL, NetworkNodeDetails::isActive,
            NetworkNodeDetails::new
        );

    private static final StreamCodec<RegistryFriendlyByteBuf, NetworkNodeDetails> DETAILS_STREAM_CODEC =
        StreamCodec.of(
            NetworkMonitorDetailsUpdatePacket::encodeDetails,
            NetworkMonitorDetailsUpdatePacket::decodeDetails
        );

    public static final StreamCodec<RegistryFriendlyByteBuf, NetworkMonitorDetailsUpdatePacket> STREAM_CODEC =
        StreamCodec.composite(
            DEVICE_ID_STREAM_CODEC, NetworkMonitorDetailsUpdatePacket::deviceId,
            DETAILS_STREAM_CODEC, NetworkMonitorDetailsUpdatePacket::details,
            NetworkMonitorDetailsUpdatePacket::new
        );

    private static void encodeDetails(final RegistryFriendlyByteBuf buf, final NetworkNodeDetails details) {
        if (details instanceof PlatformNetworkNodeDetails platformDetails) {
            buf.writeBoolean(true);
            PlatformNetworkNodeDetails.STREAM_CODEC.encode(buf, platformDetails);
        } else {
            buf.writeBoolean(false);
            BASE_DETAILS_STREAM_CODEC.encode(buf, details);
        }
    }

    private static NetworkNodeDetails decodeDetails(final RegistryFriendlyByteBuf buf) {
        final boolean platformDetails = buf.readBoolean();
        return platformDetails
            ? PlatformNetworkNodeDetails.STREAM_CODEC.decode(buf)
            : BASE_DETAILS_STREAM_CODEC.decode(buf);
    }

    public static void handle(final NetworkMonitorDetailsUpdatePacket packet, final PacketContext ctx) {
        if (ctx.getPlayer().containerMenu instanceof NetworkMonitorContainerMenu networkMonitor) {
            networkMonitor.updateDetails(packet.deviceId.map(MonitorNodeId::new).orElse(null), packet.details);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_TYPE;
    }
}
