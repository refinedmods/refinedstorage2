package com.refinedmods.refinedstorage.common.support.resource;

import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.common.RefinedStorageApiTest;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceContainerContents;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounterException;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.Test;

import static com.refinedmods.refinedstorage.common.support.resource.ResourceCodecs.MAX_UNTRUSTED_NBT_DEPTH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@RefinedStorageApiTest
class ResourceCodecsTest {
    private static final RegistryAccess REGISTRY_ACCESS =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final DataComponentPatch NAMED = DataComponentPatch.builder()
        .set(DataComponents.CUSTOM_NAME, Component.literal("Named"))
        .build();
    private static final ItemResource NAMED_DIRT = new ItemResource(Items.DIRT, NAMED);
    private static final FluidResource NAMED_WATER = new FluidResource(Fluids.WATER, NAMED);
    private static final int ITEM_STACK_LEVELS = 2;
    private static final int ITEM_RESOURCE_LEVELS = 2;
    private static final int RESOURCE_AMOUNT_LEVELS = 3;

    @Test
    void shouldSendItemResource() {
        // Act
        final PlatformResourceKey received = send(ResourceCodecs.STREAM_CODEC, NAMED_DIRT);

        // Assert
        assertThat(received).isEqualTo(NAMED_DIRT);
    }

    @Test
    void shouldSendFluidResource() {
        // Act
        final PlatformResourceKey received = send(ResourceCodecs.STREAM_CODEC, NAMED_WATER);

        // Assert
        assertThat(received).isEqualTo(NAMED_WATER);
    }

    @Test
    void shouldSendItemResourceWithItemCodec() {
        // Act
        final ItemResource received = send(ResourceCodecs.ITEM_STREAM_CODEC, NAMED_DIRT);

        // Assert
        assertThat(received).isEqualTo(NAMED_DIRT);
    }

    @Test
    void shouldSendFluidResourceWithFluidCodec() {
        // Act
        final FluidResource received = send(ResourceCodecs.FLUID_STREAM_CODEC, NAMED_WATER);

        // Assert
        assertThat(received).isEqualTo(NAMED_WATER);
    }

    @Test
    void shouldSendResourceAmount() {
        // Arrange
        final ResourceAmount resourceAmount = new ResourceAmount(NAMED_DIRT, 123);

        // Act
        final ResourceAmount received = send(ResourceCodecs.AMOUNT_STREAM_CODEC, resourceAmount);

        // Assert
        assertThat(received).isEqualTo(resourceAmount);
    }

    @Test
    void shouldSendOptionalResourceAmount() {
        // Arrange
        final Optional<ResourceAmount> present = Optional.of(new ResourceAmount(NAMED_WATER, 1000));

        // Act
        final Optional<ResourceAmount> receivedPresent = send(ResourceCodecs.AMOUNT_STREAM_OPTIONAL_CODEC, present);
        final Optional<ResourceAmount> receivedEmpty = send(
            ResourceCodecs.AMOUNT_STREAM_OPTIONAL_CODEC,
            Optional.empty()
        );

        // Assert
        assertThat(receivedPresent).isEqualTo(present);
        assertThat(receivedEmpty).isEmpty();
    }

    @Test
    void shouldNotSendResourceAmountWithNonPlatformResource() {
        // Arrange
        final ResourceAmount resourceAmount = new ResourceAmount(new NonPlatformResource(), 1);

        // Act & assert
        assertThatThrownBy(() -> send(ResourceCodecs.AMOUNT_STREAM_CODEC, resourceAmount))
            .isInstanceOf(DecoderException.class);
    }

    @Test
    void shouldSendDeeplyNestedDataSoExistingResourcesSyncToClients() {
        // Arrange
        final ItemResource deep = itemResource(300);

        // Act
        final PlatformResourceKey received = send(ResourceCodecs.STREAM_CODEC, deep);

        // Assert
        assertThat(received).isEqualTo(deep);
    }

    @Test
    void shouldSaveItemResource() {
        // Act
        final PlatformResourceKey loaded = saveAndLoad(ResourceCodecs.CODEC, NAMED_DIRT);

        // Assert
        assertThat(loaded).isEqualTo(NAMED_DIRT);
    }

    @Test
    void shouldSaveFluidResource() {
        // Act
        final PlatformResourceKey loaded = saveAndLoad(ResourceCodecs.CODEC, NAMED_WATER);

        // Assert
        assertThat(loaded).isEqualTo(NAMED_WATER);
    }

    @Test
    void shouldSaveResourceAmount() {
        // Arrange
        final ResourceAmount resourceAmount = new ResourceAmount(NAMED_WATER, 2500);

        // Act
        final ResourceAmount loaded = saveAndLoad(ResourceCodecs.AMOUNT_CODEC, resourceAmount);

        // Assert
        assertThat(loaded).isEqualTo(resourceAmount);
    }

    @Test
    void shouldSaveContainerContentsWithEmptySlots() {
        // Arrange
        final ResourceContainerContents contents = new ResourceContainerContents(List.of(
            Optional.of(new ResourceAmount(NAMED_DIRT, 5)),
            Optional.empty(),
            Optional.of(new ResourceAmount(NAMED_WATER, 1000))
        ));

        // Act
        final ResourceContainerContents loaded = saveAndLoad(ResourceCodecs.CONTAINER_CONTENTS_CODEC, contents);

        // Assert
        assertThat(loaded).isEqualTo(contents);
    }

    @Test
    void shouldSaveItemResourceWithNativeItemCodec() {
        // Act
        final ResourceKey loaded = saveAndLoad(ResourceCodecs.NATIVE_ITEM_CODEC, NAMED_DIRT);

        // Assert
        assertThat(loaded).isEqualTo(NAMED_DIRT);
    }

    @Test
    void shouldNotSaveFluidResourceWithNativeItemCodec() {
        // Act & assert
        assertThatThrownBy(() -> saveAndLoad(ResourceCodecs.NATIVE_ITEM_CODEC, NAMED_WATER))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldSaveFluidResourceWithNativeFluidCodec() {
        // Act
        final ResourceKey loaded = saveAndLoad(ResourceCodecs.NATIVE_FLUID_CODEC, NAMED_WATER);

        // Assert
        assertThat(loaded).isEqualTo(NAMED_WATER);
    }

    @Test
    void shouldNotSaveItemResourceWithNativeFluidCodec() {
        // Act & assert
        assertThatThrownBy(() -> saveAndLoad(ResourceCodecs.NATIVE_FLUID_CODEC, NAMED_DIRT))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldAcceptUntrustedItemStackAtMaximumDepth() {
        // Arrange
        final ItemStack stack = itemStack(MAX_UNTRUSTED_NBT_DEPTH - ITEM_STACK_LEVELS);

        // Act
        final ItemStack decoded = send(ResourceCodecs.UNTRUSTED_ITEM_STACK_STREAM_CODEC, stack);

        // Assert
        assertThat(ItemStack.isSameItemSameComponents(decoded, stack)).isTrue();
    }

    @Test
    void shouldRejectUntrustedItemStackBeyondMaximumDepth() {
        // Arrange
        final ItemStack stack = itemStack(MAX_UNTRUSTED_NBT_DEPTH - ITEM_STACK_LEVELS + 1);

        // Act & assert
        assertThatThrownBy(() -> send(ResourceCodecs.UNTRUSTED_ITEM_STACK_STREAM_CODEC, stack))
            .isInstanceOf(NbtAccounterException.class);
    }

    @Test
    void shouldAcceptUntrustedResourceAtMaximumDepth() {
        // Arrange
        final PlatformResourceKey resource = itemResource(MAX_UNTRUSTED_NBT_DEPTH - ITEM_RESOURCE_LEVELS);

        // Act
        final PlatformResourceKey decoded = send(ResourceCodecs.UNTRUSTED_STREAM_CODEC, resource);

        // Assert
        assertThat(decoded).isEqualTo(resource);
    }

    @Test
    void shouldRejectUntrustedResourceBeyondMaximumDepth() {
        // Arrange
        final PlatformResourceKey resource = itemResource(MAX_UNTRUSTED_NBT_DEPTH - ITEM_RESOURCE_LEVELS + 1);

        // Act & assert
        assertThatThrownBy(() -> send(ResourceCodecs.UNTRUSTED_STREAM_CODEC, resource))
            .isInstanceOf(NbtAccounterException.class);
    }

    @Test
    void shouldAcceptUntrustedItemResourceAtMaximumDepth() {
        // Arrange
        final ItemResource resource = itemResource(MAX_UNTRUSTED_NBT_DEPTH - ITEM_RESOURCE_LEVELS);

        // Act
        final ItemResource decoded = send(ResourceCodecs.UNTRUSTED_ITEM_STREAM_CODEC, resource);

        // Assert
        assertThat(decoded).isEqualTo(resource);
    }

    @Test
    void shouldRejectUntrustedItemResourceBeyondMaximumDepth() {
        // Arrange
        final ItemResource resource = itemResource(MAX_UNTRUSTED_NBT_DEPTH - ITEM_RESOURCE_LEVELS + 1);

        // Act & assert
        assertThatThrownBy(() -> send(ResourceCodecs.UNTRUSTED_ITEM_STREAM_CODEC, resource))
            .isInstanceOf(NbtAccounterException.class);
    }

    @Test
    void shouldAcceptUntrustedResourceAmountAtMaximumDepth() {
        // Arrange
        final ResourceAmount resourceAmount = new ResourceAmount(
            itemResource(MAX_UNTRUSTED_NBT_DEPTH - RESOURCE_AMOUNT_LEVELS),
            10
        );

        // Act
        final ResourceAmount decoded = send(ResourceCodecs.UNTRUSTED_AMOUNT_STREAM_CODEC, resourceAmount);

        // Assert
        assertThat(decoded).isEqualTo(resourceAmount);
    }

    @Test
    void shouldRejectUntrustedResourceAmountBeyondMaximumDepth() {
        // Arrange
        final ResourceAmount resourceAmount = new ResourceAmount(
            itemResource(MAX_UNTRUSTED_NBT_DEPTH - RESOURCE_AMOUNT_LEVELS + 1),
            10
        );

        // Act & assert
        assertThatThrownBy(() -> send(ResourceCodecs.UNTRUSTED_AMOUNT_STREAM_CODEC, resourceAmount))
            .isInstanceOf(NbtAccounterException.class);
    }

    @Test
    void shouldSendUntrustedItemStackWithCountOfOne() {
        // Arrange
        final ItemStack stack = new ItemStack(Items.DIRT, 5);

        // Act
        final ItemStack decoded = send(ResourceCodecs.UNTRUSTED_ITEM_STACK_STREAM_CODEC, stack);

        // Assert
        assertThat(decoded.getItem()).isEqualTo(Items.DIRT);
        assertThat(decoded.getCount()).isEqualTo(1);
    }

    private static <T> T send(final StreamCodec<RegistryFriendlyByteBuf, T> codec, final T value) {
        final RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRY_ACCESS);
        codec.encode(buf, value);
        return codec.decode(buf);
    }

    private static <T> T saveAndLoad(final Codec<T> codec, final T value) {
        final DynamicOps<Tag> ops = REGISTRY_ACCESS.createSerializationContext(NbtOps.INSTANCE);
        final Tag saved = codec.encodeStart(ops, value).getOrThrow();
        return codec.parse(ops, saved).getOrThrow();
    }

    private static ItemStack itemStack(final int customDataDepth) {
        final ItemStack stack = new ItemStack(Items.DIRT);
        stack.applyComponents(nestedCustomData(customDataDepth));
        return stack;
    }

    private static ItemResource itemResource(final int customDataDepth) {
        return new ItemResource(Items.DIRT, nestedCustomData(customDataDepth));
    }

    private static DataComponentPatch nestedCustomData(final int depth) {
        return DataComponentPatch.builder()
            .set(DataComponents.CUSTOM_DATA, CustomData.of(nestedTag(depth)))
            .build();
    }

    private static CompoundTag nestedTag(final int depth) {
        final CompoundTag root = new CompoundTag();
        CompoundTag current = root;
        for (int i = 1; i < depth; ++i) {
            final CompoundTag child = new CompoundTag();
            current.put("child", child);
            current = child;
        }
        return root;
    }

    private record NonPlatformResource() implements ResourceKey {
    }
}
