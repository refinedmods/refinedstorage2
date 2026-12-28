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

import static com.refinedmods.refinedstorage.common.support.resource.ResourceCodecs.MAX_UNTRUSTED_NBT_DEPTH;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SetupMinecraft.class)
class ItemNestingTest {
    private static final RegistryAccess REGISTRY_ACCESS =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final int COMPONENTS_LEVELS = 1;

    @Test
    void shouldAllowItemWithoutComponents() {
        // Arrange
        final ItemStack stack = new ItemStack(Items.DIRT);

        // Act
        final boolean tooDeep = ItemNesting.isTooDeep(stack, REGISTRY_ACCESS);

        // Assert
        assertThat(tooDeep).isFalse();
    }

    @Test
    void shouldAllowItemWithShallowComponents() {
        // Arrange
        final ItemStack stack = new ItemStack(Items.DIRT);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Named"));

        // Act
        final boolean tooDeep = ItemNesting.isTooDeep(stack, REGISTRY_ACCESS);

        // Assert
        assertThat(tooDeep).isFalse();
    }

    @Test
    void shouldAllowItemAtMaximumDepth() {
        // Arrange
        final ItemStack stack = itemStack(MAX_UNTRUSTED_NBT_DEPTH - COMPONENTS_LEVELS);

        // Act
        final boolean tooDeep = ItemNesting.isTooDeep(stack, REGISTRY_ACCESS);

        // Assert
        assertThat(tooDeep).isFalse();
    }

    @Test
    void shouldNotAllowItemBeyondMaximumDepth() {
        // Arrange
        final ItemStack stack = itemStack(MAX_UNTRUSTED_NBT_DEPTH - COMPONENTS_LEVELS + 1);

        // Act
        final boolean tooDeep = ItemNesting.isTooDeep(stack, REGISTRY_ACCESS);

        // Assert
        assertThat(tooDeep).isTrue();
    }

    private static ItemStack itemStack(final int customDataDepth) {
        final ItemStack stack = new ItemStack(Items.DIRT);
        stack.applyComponents(DataComponentPatch.builder()
            .set(DataComponents.CUSTOM_DATA, CustomData.of(nestedTag(customDataDepth)))
            .build());
        return stack;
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
}
