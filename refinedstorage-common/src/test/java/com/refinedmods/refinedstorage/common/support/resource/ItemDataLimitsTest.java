package com.refinedmods.refinedstorage.common.support.resource;

import com.refinedmods.refinedstorage.common.SetupMinecraft;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static com.refinedmods.refinedstorage.common.support.resource.ResourceCodecs.MAX_UNTRUSTED_NBT_BYTES;
import static com.refinedmods.refinedstorage.common.support.resource.ResourceCodecs.MAX_UNTRUSTED_NBT_DEPTH;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SetupMinecraft.class)
class ItemDataLimitsTest {
    private static final RegistryAccess REGISTRY_ACCESS =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final int COMPONENTS_LEVELS = 1;
    private static final String CUSTOM_DATA_KEY = "minecraft:custom_data";
    private static final String BYTES_KEY = "bytes";
    private static final int COMPOUND_BYTES = 48;
    private static final int COMPOUND_ENTRY_BYTES = 36;
    private static final int KEY_BYTES = 28;
    private static final int BYTE_ARRAY_BYTES = 24;
    private static final long MAX_BYTE_ARRAY_LENGTH = MAX_UNTRUSTED_NBT_BYTES
        - 2 * COMPOUND_BYTES
        - 2 * COMPOUND_ENTRY_BYTES
        - keyBytes(CUSTOM_DATA_KEY)
        - keyBytes(BYTES_KEY)
        - BYTE_ARRAY_BYTES;

    @Test
    void shouldAllowItemWithoutComponents() {
        // Arrange
        final ItemStack stack = new ItemStack(Items.DIRT);

        // Act
        final boolean exceeded = ItemDataLimits.isExceeded(stack, REGISTRY_ACCESS);

        // Assert
        assertThat(exceeded).isFalse();
    }

    @Test
    void shouldAllowItemWithSmallComponents() {
        // Arrange
        final ItemStack stack = new ItemStack(Items.DIRT);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Named"));

        // Act
        final boolean exceeded = ItemDataLimits.isExceeded(stack, REGISTRY_ACCESS);

        // Assert
        assertThat(exceeded).isFalse();
    }

    @Test
    void shouldAllowItemAtMaximumDepth() {
        // Arrange
        final ItemStack stack = withCustomData(nestedTag(MAX_UNTRUSTED_NBT_DEPTH - COMPONENTS_LEVELS));

        // Act
        final boolean exceeded = ItemDataLimits.isExceeded(stack, REGISTRY_ACCESS);

        // Assert
        assertThat(exceeded).isFalse();
    }

    @Test
    void shouldNotAllowItemBeyondMaximumDepth() {
        // Arrange
        final ItemStack stack = withCustomData(nestedTag(MAX_UNTRUSTED_NBT_DEPTH - COMPONENTS_LEVELS + 1));

        // Act
        final boolean exceeded = ItemDataLimits.isExceeded(stack, REGISTRY_ACCESS);

        // Assert
        assertThat(exceeded).isTrue();
    }

    @Test
    void shouldAllowItemAtMaximumSize() {
        // Arrange
        final ItemStack stack = withCustomData(bytesTag(MAX_BYTE_ARRAY_LENGTH));

        // Act
        final boolean exceeded = ItemDataLimits.isExceeded(stack, REGISTRY_ACCESS);

        // Assert
        assertThat(exceeded).isFalse();
    }

    @Test
    void shouldNotAllowItemBeyondMaximumSize() {
        // Arrange
        final ItemStack stack = withCustomData(bytesTag(MAX_BYTE_ARRAY_LENGTH + 1));

        // Act
        final boolean exceeded = ItemDataLimits.isExceeded(stack, REGISTRY_ACCESS);

        // Assert
        assertThat(exceeded).isTrue();
    }

    private static ItemStack withCustomData(final CompoundTag tag) {
        final ItemStack stack = new ItemStack(Items.DIRT);
        stack.applyComponents(DataComponentPatch.builder()
            .set(DataComponents.CUSTOM_DATA, CustomData.of(tag))
            .build());
        return stack;
    }

    private static CompoundTag bytesTag(final long length) {
        final CompoundTag tag = new CompoundTag();
        tag.putByteArray(BYTES_KEY, new byte[(int) length]);
        return tag;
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

    private static long keyBytes(final String key) {
        return KEY_BYTES + 2L * key.length();
    }
}
