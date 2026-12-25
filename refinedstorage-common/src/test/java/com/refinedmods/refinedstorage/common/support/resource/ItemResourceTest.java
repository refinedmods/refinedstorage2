package com.refinedmods.refinedstorage.common.support.resource;

import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.common.MinecraftRegistriesTest;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@MinecraftRegistriesTest
class ItemResourceTest {
    private static final DataComponentPatch NAMED = DataComponentPatch.builder()
        .set(DataComponents.CUSTOM_NAME, Component.literal("Named"))
        .build();
    private static final DataComponentPatch SMALL_STACKS = DataComponentPatch.builder()
        .set(DataComponents.MAX_STACK_SIZE, 8)
        .build();

    @Test
    @SuppressWarnings("ConstantConditions")
    void shouldNotCreateWithoutItem() {
        // Act & assert
        assertThrows(NullPointerException.class, () -> new ItemResource(null));
    }

    @Test
    @SuppressWarnings("ConstantConditions")
    void shouldNotCreateWithoutComponents() {
        // Act & assert
        assertThrows(NullPointerException.class, () -> new ItemResource(Items.DIRT, null));
    }

    @Test
    void shouldCreateWithoutComponents() {
        // Act
        final ItemResource sut = new ItemResource(Items.DIRT);

        // Assert
        assertThat(sut.item()).isEqualTo(Items.DIRT);
        assertThat(sut.components()).isEqualTo(DataComponentPatch.EMPTY);
    }

    @Test
    void shouldCreateItemStackOfOne() {
        // Arrange
        final ItemResource sut = new ItemResource(Items.DIRT, NAMED);

        // Act
        final ItemStack stack = sut.toItemStack();

        // Assert
        assertThat(stack.getItem()).isEqualTo(Items.DIRT);
        assertThat(stack.getCount()).isEqualTo(1);
        assertThat(stack.getComponentsPatch()).isEqualTo(NAMED);
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 32, 64, 65, Integer.MAX_VALUE - 1, Integer.MAX_VALUE})
    void shouldCreateItemStackWithAmount(final long amount) {
        // Arrange
        final ItemResource sut = new ItemResource(Items.DIRT, NAMED);

        // Act
        final ItemStack stack = sut.toItemStack(amount);

        // Assert
        assertThat(stack.getItem()).isEqualTo(Items.DIRT);
        assertThat(stack.getCount()).isEqualTo((int) amount);
        assertThat(stack.getComponentsPatch()).isEqualTo(NAMED);
    }

    @ParameterizedTest
    @ValueSource(longs = {Integer.MAX_VALUE + 1L, Integer.MAX_VALUE + 1500L, Long.MAX_VALUE})
    void shouldCapItemStackCountWhenAmountExceedsIntRange(final long amount) {
        // Arrange
        final ItemResource sut = new ItemResource(Items.DIRT);

        // Act
        final ItemStack stack = sut.toItemStack(amount);

        // Assert
        assertThat(stack.getItem()).isEqualTo(Items.DIRT);
        assertThat(stack.getCount()).isEqualTo(Integer.MAX_VALUE);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1, Integer.MIN_VALUE, Long.MIN_VALUE})
    void shouldNotCreateItemStackWithoutPositiveAmount(final long amount) {
        // Arrange
        final ItemResource sut = new ItemResource(Items.DIRT);

        // Act
        final IllegalArgumentException e = assertThrows(
            IllegalArgumentException.class,
            () -> sut.toItemStack(amount)
        );

        // Assert
        assertThat(e).hasMessage("Amount must be larger than 0");
    }

    @Test
    void shouldCreateFromItemStack() {
        // Arrange
        final ItemStack stack = new ItemStack(Items.DIRT, 5);
        stack.applyComponents(NAMED);

        // Act
        final ItemResource sut = ItemResource.ofItemStack(stack);

        // Assert
        assertThat(sut).isEqualTo(new ItemResource(Items.DIRT, NAMED));
    }

    @Test
    void shouldNormalizeByRemovingComponents() {
        // Arrange
        final ItemResource sut = new ItemResource(Items.DIRT, NAMED);

        // Act
        final ResourceKey normalized = sut.normalize();

        // Assert
        assertThat(normalized).isEqualTo(new ItemResource(Items.DIRT));
    }

    @Test
    void shouldIgnoreComponentsForInterfaceExportLimit() {
        // Arrange
        final ItemResource sut = new ItemResource(Items.DIRT, SMALL_STACKS);

        // Act
        final long limit = sut.getInterfaceExportLimit();

        // Assert
        assertThat(limit).isEqualTo(Items.DIRT.getDefaultMaxStackSize());
    }

    @Test
    void shouldRespectComponentsForProcessingPatternLimit() {
        // Arrange
        final ItemResource sut = new ItemResource(Items.DIRT, SMALL_STACKS);

        // Act
        final long limit = sut.getProcessingPatternLimit();

        // Assert
        assertThat(limit).isEqualTo(8);
    }

    @Test
    void shouldBeItemResourceType() {
        // Act & assert
        assertThat(new ItemResource(Items.DIRT).getResourceType()).isEqualTo(ResourceTypes.ITEM);
    }

    @Test
    void shouldBeEqualWhenItemAndComponentsAreEqual() {
        // Arrange
        final ItemResource a = new ItemResource(Items.DIRT, NAMED);
        final ItemResource b = new ItemResource(Items.DIRT, NAMED);

        // Act & assert
        assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
    }

    @Test
    void shouldNotBeEqualWhenItemOrComponentsDiffer() {
        // Arrange
        final ItemResource sut = new ItemResource(Items.DIRT, NAMED);

        // Act & assert
        assertThat(sut)
            .isNotEqualTo(new ItemResource(Items.GLASS, NAMED))
            .isNotEqualTo(new ItemResource(Items.DIRT))
            .isNotEqualTo(new FluidResource(Fluids.WATER));
    }

    @Test
    void shouldIncludeItemAndComponentsInString() {
        // Arrange
        final ItemResource sut = new ItemResource(Items.DIRT, NAMED);

        // Act
        final String result = sut.toString();

        // Assert
        assertThat(result)
            .startsWith("ItemResource[")
            .contains("item=" + Items.DIRT)
            .contains("components=" + NAMED);
    }
}
