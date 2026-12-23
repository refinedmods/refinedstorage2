package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsElement;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public class PlatformNetworkNodeDetails extends NetworkNodeDetails {
    public static final StreamCodec<RegistryFriendlyByteBuf, PlatformNetworkNodeDetails> STREAM_CODEC =
        StreamCodec.composite(
            ByteBufCodecs.LONG, PlatformNetworkNodeDetails::getEnergyUsage,
            ByteBufCodecs.BOOL, PlatformNetworkNodeDetails::isActive,
            ByteBufCodecs.collection(ArrayList::new, StreamCodec.of(
                PlatformNetworkNodeDetails::encodeElement,
                PlatformNetworkNodeDetails::decodeElement
            )),
            PlatformNetworkNodeDetails::getElements,
            ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.BOOL),
            PlatformNetworkNodeDetails::getIndented,
            PlatformNetworkNodeDetails::new
        );

    private List<NetworkNodeDetailsElement> elements;
    private final List<Boolean> indented;

    public PlatformNetworkNodeDetails(final long energyUsage,
                                      final boolean active,
                                      final List<NetworkNodeDetailsElement> elements,
                                      final List<Boolean> indented) {
        super(energyUsage, active);
        if (elements.size() != indented.size()) {
            throw new IllegalArgumentException("Every element needs an indentation");
        }
        this.elements = List.copyOf(elements);
        this.indented = List.copyOf(indented);
    }

    public List<NetworkNodeDetailsElement> getElements() {
        return elements;
    }

    private List<Boolean> getIndented() {
        return indented;
    }

    public boolean isIndented(final int index) {
        return indented.get(index);
    }

    public Optional<NetworkNodeDetailsElements.Progress> getProgress() {
        return getElement(NetworkNodeDetailsElements.Progress.class);
    }

    public Optional<NetworkNodeDetailsElements.StorageContents> getStorageContents() {
        return getElement(NetworkNodeDetailsElements.StorageContents.class);
    }

    private <T extends NetworkNodeDetailsElement> Optional<T> getElement(final Class<T> type) {
        return elements.stream().filter(type::isInstance).map(type::cast).findFirst();
    }

    public boolean containsPattern(final ItemStack stack) {
        for (final NetworkNodeDetailsElement element : elements) {
            if (element instanceof NetworkNodeDetailsElements.Patterns(List<ItemStack> patterns)) {
                for (final ItemStack pattern : patterns) {
                    if (pattern == stack) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public void updateEnergy(final long stored, final long capacity) {
        this.elements = elements.stream()
            .map(element -> element instanceof NetworkNodeDetailsElements.Energy
                ? new NetworkNodeDetailsElements.Energy(stored, capacity)
                : element)
            .toList();
    }

    public void updateProgress(final long stored, final long capacity) {
        this.elements = elements.stream()
            .map(element -> element instanceof NetworkNodeDetailsElements.Progress progress
                ? new NetworkNodeDetailsElements.Progress(stored, capacity, progress.hasCapacity())
                : element)
            .toList();
    }

    @SuppressWarnings("unchecked")
    private static void encodeElement(final RegistryFriendlyByteBuf buf, final NetworkNodeDetailsElement element) {
        final StreamCodec<RegistryFriendlyByteBuf, NetworkNodeDetailsElement> streamCodec =
            (StreamCodec<RegistryFriendlyByteBuf, NetworkNodeDetailsElement>) element.getStreamCodec();
        final Identifier id = RefinedStorageApi.INSTANCE.getNetworkNodeDetailsElementStreamCodecRegistry()
            .getId(streamCodec)
            .orElseThrow(() -> new IllegalArgumentException(
                "No stream codec registered for network node details element " + element.getClass()
            ));
        buf.writeIdentifier(id);
        streamCodec.encode(buf, element);
    }

    private static NetworkNodeDetailsElement decodeElement(final RegistryFriendlyByteBuf buf) {
        final Identifier id = buf.readIdentifier();
        return RefinedStorageApi.INSTANCE.getNetworkNodeDetailsElementStreamCodecRegistry()
            .get(id)
            .orElseThrow(() -> new IllegalArgumentException("Unknown network node details element " + id))
            .decode(buf);
    }
}
