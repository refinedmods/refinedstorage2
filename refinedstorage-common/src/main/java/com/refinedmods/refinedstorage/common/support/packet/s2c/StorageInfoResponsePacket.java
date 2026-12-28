package com.refinedmods.refinedstorage.common.support.packet.s2c;

import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.storage.StorageInfo;
import com.refinedmods.refinedstorage.common.api.storage.StorageType;
import com.refinedmods.refinedstorage.common.storage.ClientStorageRepository;

import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;

public record StorageInfoResponsePacket(UUID storageId, long stored, long capacity, Optional<StorageType> storageType)
    implements CustomPacketPayload {
    public static final Type<StorageInfoResponsePacket> PACKET_TYPE = new Type<>(
        createIdentifier("storage_info_response")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, StorageInfoResponsePacket> STREAM_CODEC =
        StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, StorageInfoResponsePacket::storageId,
            ByteBufCodecs.VAR_LONG, StorageInfoResponsePacket::stored,
            ByteBufCodecs.VAR_LONG, StorageInfoResponsePacket::capacity,
            ByteBufCodecs.optional(RefinedStorageApi.INSTANCE.getStorageTypeRegistry().streamCodec()),
            StorageInfoResponsePacket::storageType,
            StorageInfoResponsePacket::new
        );

    public static void handle(final StorageInfoResponsePacket packet) {
        final ClientStorageRepository storageRepository =
            (ClientStorageRepository) RefinedStorageApi.INSTANCE.getClientStorageRepository();
        storageRepository.updateInfo(
            packet.storageId,
            new StorageInfo(packet.stored, packet.capacity, packet.storageType.orElse(null))
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_TYPE;
    }
}
