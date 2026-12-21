package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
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

    public Optional<NetworkNodeDetailsElement.Progress> getProgress() {
        return getElement(NetworkNodeDetailsElement.Progress.class);
    }

    public Optional<NetworkNodeDetailsElement.StorageContents> getStorageContents() {
        return getElement(NetworkNodeDetailsElement.StorageContents.class);
    }

    private <T extends NetworkNodeDetailsElement> Optional<T> getElement(final Class<T> type) {
        return elements.stream().filter(type::isInstance).map(type::cast).findFirst();
    }

    public boolean containsPattern(final ItemStack stack) {
        for (final NetworkNodeDetailsElement element : elements) {
            if (element instanceof NetworkNodeDetailsElement.Patterns(List<ItemStack> patterns)) {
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
            .map(element -> element instanceof NetworkNodeDetailsElement.Energy
                ? new NetworkNodeDetailsElement.Energy(stored, capacity)
                : element)
            .toList();
    }

    public void updateProgress(final long stored, final long capacity) {
        this.elements = elements.stream()
            .map(element -> element instanceof NetworkNodeDetailsElement.Progress progress
                ? new NetworkNodeDetailsElement.Progress(stored, capacity, progress.hasCapacity())
                : element)
            .toList();
    }

    private static void encodeElement(final RegistryFriendlyByteBuf buf, final NetworkNodeDetailsElement element) {
        switch (element) {
            case NetworkNodeDetailsElement.Text text -> {
                buf.writeVarInt(0);
                NetworkNodeDetailsElement.Text.STREAM_CODEC.encode(buf, text);
            }
            case NetworkNodeDetailsElement.Resources resources -> {
                buf.writeVarInt(1);
                NetworkNodeDetailsElement.Resources.STREAM_CODEC.encode(buf, resources);
            }
            case NetworkNodeDetailsElement.Items items -> {
                buf.writeVarInt(2);
                NetworkNodeDetailsElement.Items.STREAM_CODEC.encode(buf, items);
            }
            case NetworkNodeDetailsElement.ResourceAmounts resourceAmounts -> {
                buf.writeVarInt(3);
                NetworkNodeDetailsElement.ResourceAmounts.STREAM_CODEC.encode(buf, resourceAmounts);
            }
            case NetworkNodeDetailsElement.Progress progress -> {
                buf.writeVarInt(4);
                NetworkNodeDetailsElement.Progress.STREAM_CODEC.encode(buf, progress);
            }
            case NetworkNodeDetailsElement.Patterns patterns -> {
                buf.writeVarInt(5);
                NetworkNodeDetailsElement.Patterns.STREAM_CODEC.encode(buf, patterns);
            }
            case NetworkNodeDetailsElement.StorageContents storageContents -> {
                buf.writeVarInt(6);
                NetworkNodeDetailsElement.StorageContents.STREAM_CODEC.encode(buf, storageContents);
            }
            case NetworkNodeDetailsElement.Energy energy -> {
                buf.writeVarInt(7);
                NetworkNodeDetailsElement.Energy.STREAM_CODEC.encode(buf, energy);
            }
        }
    }

    private static NetworkNodeDetailsElement decodeElement(final RegistryFriendlyByteBuf buf) {
        return switch (buf.readVarInt()) {
            case 0 -> NetworkNodeDetailsElement.Text.STREAM_CODEC.decode(buf);
            case 1 -> NetworkNodeDetailsElement.Resources.STREAM_CODEC.decode(buf);
            case 2 -> NetworkNodeDetailsElement.Items.STREAM_CODEC.decode(buf);
            case 3 -> NetworkNodeDetailsElement.ResourceAmounts.STREAM_CODEC.decode(buf);
            case 4 -> NetworkNodeDetailsElement.Progress.STREAM_CODEC.decode(buf);
            case 5 -> NetworkNodeDetailsElement.Patterns.STREAM_CODEC.decode(buf);
            case 6 -> NetworkNodeDetailsElement.StorageContents.STREAM_CODEC.decode(buf);
            case 7 -> NetworkNodeDetailsElement.Energy.STREAM_CODEC.decode(buf);
            default -> throw new IllegalArgumentException("Unknown network node details element");
        };
    }
}
