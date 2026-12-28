package com.refinedmods.refinedstorage.common.support.packet.s2c;

import com.refinedmods.refinedstorage.common.autocrafting.autocraftermanager.AutocrafterManagerContainerMenu;
import com.refinedmods.refinedstorage.common.autocrafting.autocraftermanager.AutocrafterManagerStatus;
import com.refinedmods.refinedstorage.common.support.packet.PacketContext;
import com.refinedmods.refinedstorage.common.util.PlatformUtil;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;

public record AutocrafterManagerStatusPacket(AutocrafterManagerStatus status) implements CustomPacketPayload {
    public static final Type<AutocrafterManagerStatusPacket> PACKET_TYPE =
        new Type<>(createIdentifier("autocrafter_manager_status"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AutocrafterManagerStatusPacket> STREAM_CODEC =
        StreamCodec.composite(
            PlatformUtil.enumStreamCodec(AutocrafterManagerStatus.values()), AutocrafterManagerStatusPacket::status,
            AutocrafterManagerStatusPacket::new
        );

    public static void handle(final AutocrafterManagerStatusPacket packet, final PacketContext ctx) {
        if (ctx.getPlayer().containerMenu instanceof AutocrafterManagerContainerMenu menu) {
            menu.onStatusChanged(packet.status);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_TYPE;
    }
}
