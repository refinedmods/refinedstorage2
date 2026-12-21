package com.refinedmods.refinedstorage.common.api.networking;

import java.util.Objects;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import org.apiguardian.api.API;
import org.jspecify.annotations.Nullable;

/**
 * The type that network nodes are grouped under in the Network Monitor.
 * Device types are equal when their ids are equal.
 *
 * @param id   the id of the device type
 * @param name the name that is shown
 */
@API(status = API.Status.STABLE, since = "3.3.0")
public record NetworkMonitorDeviceType(Identifier id, Component name) {
    /**
     * Sends a device type to the client.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, NetworkMonitorDeviceType> STREAM_CODEC =
        StreamCodec.composite(
            Identifier.STREAM_CODEC, NetworkMonitorDeviceType::id,
            ComponentSerialization.STREAM_CODEC, NetworkMonitorDeviceType::name,
            NetworkMonitorDeviceType::new
        );

    @Override
    public boolean equals(@Nullable final Object o) {
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        final NetworkMonitorDeviceType that = (NetworkMonitorDeviceType) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
