package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsElement;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;
import com.refinedmods.refinedstorage.common.support.resource.ResourceCodecs;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

public final class NetworkNodeDetailsElements {
    private NetworkNodeDetailsElements() {
    }

    public record Text(Component text, Optional<Component> rightText) implements NetworkNodeDetailsElement {
        public static final StreamCodec<RegistryFriendlyByteBuf, Text> STREAM_CODEC = StreamCodec.composite(
            ComponentSerialization.STREAM_CODEC, Text::text,
            ByteBufCodecs.optional(ComponentSerialization.STREAM_CODEC), Text::rightText,
            Text::new
        );

        public Text(final Component text) {
            this(text, Optional.empty());
        }

        public Text(final Component text, final Component rightText) {
            this(text, Optional.of(rightText));
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, Text> getStreamCodec() {
            return STREAM_CODEC;
        }
    }

    public record Resources(List<Optional<ResourceKey>> resources) implements NetworkNodeDetailsElement {
        public static final StreamCodec<RegistryFriendlyByteBuf, Resources> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.collection(
                ArrayList::new,
                ByteBufCodecs.optional(ResourceCodecs.STREAM_CODEC.map(
                    resource -> resource,
                    PlatformResourceKey.class::cast
                ))
            ), Resources::resources,
            Resources::new
        );

        public Resources {
            resources = List.copyOf(resources);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, Resources> getStreamCodec() {
            return STREAM_CODEC;
        }
    }

    public record ResourceAmounts(List<Optional<ResourceAmount>> resources) implements NetworkNodeDetailsElement {
        public static final StreamCodec<RegistryFriendlyByteBuf, ResourceAmounts> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.optional(ResourceCodecs.AMOUNT_STREAM_CODEC)),
            ResourceAmounts::resources,
            ResourceAmounts::new
        );

        public ResourceAmounts {
            resources = List.copyOf(resources);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ResourceAmounts> getStreamCodec() {
            return STREAM_CODEC;
        }
    }

    public record Progress(long stored, long capacity, boolean hasCapacity) implements NetworkNodeDetailsElement {
        public static final StreamCodec<RegistryFriendlyByteBuf, Progress> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.LONG, Progress::stored,
            ByteBufCodecs.LONG, Progress::capacity,
            ByteBufCodecs.BOOL, Progress::hasCapacity,
            Progress::new
        );

        public double getProgress() {
            if (!hasCapacity || capacity <= 0) {
                return 0;
            }
            return (double) stored / (double) capacity;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, Progress> getStreamCodec() {
            return STREAM_CODEC;
        }
    }

    public record Energy(long stored, long capacity) implements NetworkNodeDetailsElement {
        public static final StreamCodec<RegistryFriendlyByteBuf, Energy> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.LONG, Energy::stored,
            ByteBufCodecs.LONG, Energy::capacity,
            Energy::new
        );

        Progress toProgress() {
            return new Progress(stored, capacity, true);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, Energy> getStreamCodec() {
            return STREAM_CODEC;
        }
    }

    public record Items(List<ItemStack> items) implements NetworkNodeDetailsElement {
        public static final StreamCodec<RegistryFriendlyByteBuf, Items> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.collection(ArrayList::new, ItemStack.OPTIONAL_STREAM_CODEC), Items::items,
            Items::new
        );

        public Items {
            items = items.stream().map(ItemStack::copy).toList();
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, Items> getStreamCodec() {
            return STREAM_CODEC;
        }
    }

    public record Patterns(List<ItemStack> patterns) implements NetworkNodeDetailsElement {
        public static final StreamCodec<RegistryFriendlyByteBuf, Patterns> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.collection(ArrayList::new, ItemStack.OPTIONAL_STREAM_CODEC), Patterns::patterns,
            Patterns::new
        );

        public Patterns {
            patterns = patterns.stream().map(ItemStack::copy).toList();
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, Patterns> getStreamCodec() {
            return STREAM_CODEC;
        }
    }

    public record StorageContents(List<ResourceAmount> contents) implements NetworkNodeDetailsElement {
        public static final StreamCodec<RegistryFriendlyByteBuf, StorageContents> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.collection(ArrayList::new, ResourceCodecs.AMOUNT_STREAM_CODEC), StorageContents::contents,
            StorageContents::new
        );

        public StorageContents {
            contents = List.copyOf(contents);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, StorageContents> getStreamCodec() {
            return STREAM_CODEC;
        }
    }
}
