package com.refinedmods.refinedstorage.common.support.packet.s2c;

import com.refinedmods.refinedstorage.common.api.grid.GridStatus;
import com.refinedmods.refinedstorage.common.grid.AbstractGridContainerMenu;
import com.refinedmods.refinedstorage.common.support.packet.PacketContext;
import com.refinedmods.refinedstorage.common.util.PlatformUtil;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;

public record GridStatusPacket(GridStatus status) implements CustomPacketPayload {
    public static final Type<GridStatusPacket> PACKET_TYPE = new Type<>(createIdentifier("grid_status"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GridStatusPacket> STREAM_CODEC = StreamCodec.composite(
        PlatformUtil.enumStreamCodec(GridStatus.values()), GridStatusPacket::status,
        GridStatusPacket::new
    );

    public static void handle(final GridStatusPacket packet, final PacketContext ctx) {
        if (ctx.getPlayer().containerMenu instanceof AbstractGridContainerMenu menu) {
            menu.onStatusChanged(packet.status);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_TYPE;
    }
}
