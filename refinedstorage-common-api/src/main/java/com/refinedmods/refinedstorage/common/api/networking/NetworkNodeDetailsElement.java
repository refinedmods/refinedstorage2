package com.refinedmods.refinedstorage.common.api.networking;

import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.RefinedStorageClientApi;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.apiguardian.api.API;

/**
 * An element of the details of a network node, shown in the Network Monitor.
 * Add one with {@link NetworkNodeDetailsBuilder#element(NetworkNodeDetailsElement)}.
 * The stream codec has to be registered on both the client and the server, in
 * {@link RefinedStorageApi#getNetworkNodeDetailsElementStreamCodecRegistry()}.
 * Show it with a renderer, registered on the client with
 * {@link RefinedStorageClientApi#registerNetworkNodeDetailsElementRenderer(Class,
 * NetworkNodeDetailsElementRendererFactory)}.
 */
@API(status = API.Status.STABLE, since = "3.3.1")
public interface NetworkNodeDetailsElement {
    /**
     * @return the stream codec that sends this element to the client, as registered in the registry
     */
    StreamCodec<RegistryFriendlyByteBuf, ? extends NetworkNodeDetailsElement> getStreamCodec();
}
