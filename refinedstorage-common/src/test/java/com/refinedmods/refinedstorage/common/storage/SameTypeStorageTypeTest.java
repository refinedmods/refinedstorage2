package com.refinedmods.refinedstorage.common.storage;

import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.common.RefinedStorageApiTest;
import com.refinedmods.refinedstorage.common.api.storage.SerializableStorage;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
import com.refinedmods.refinedstorage.common.support.resource.ResourceCodecs;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@RefinedStorageApiTest
class SameTypeStorageTypeTest {
    private static final int MAX_LOADABLE_NBT_DEPTH = 512;
    private static final int STORAGE_FILE_LEVELS_ABOVE_CUSTOM_DATA = 7;
    private static final int MAX_CUSTOM_DATA_DEPTH = MAX_LOADABLE_NBT_DEPTH - STORAGE_FILE_LEVELS_ABOVE_CUSTOM_DATA;
    private static final String STORAGE_ID = "c4f1a7a2-2b1e-4c9b-9d8e-3a7f6b5e4d3c";

    private final SameTypeStorageType<ItemResource> sut = new SameTypeStorageType<>(
        ResourceCodecs.ITEM_CODEC,
        ItemResource.class::isInstance,
        ItemResource.class::cast,
        1,
        64
    );

    @Test
    void shouldSkipResourceThatIsNestedTooDeeplyToLoad() throws IOException {
        // Arrange
        final ItemResource dirt = new ItemResource(Items.DIRT);
        final ItemResource deeplyNestedStone = stoneWithCustomDataOfDepth(MAX_CUSTOM_DATA_DEPTH + 1);
        final SerializableStorage storage = sut.create(null, () -> {
        });
        storage.insert(dirt, 1, Action.EXECUTE, Actor.EMPTY);
        storage.insert(deeplyNestedStone, 2, Action.EXECUTE, Actor.EMPTY);

        // Act
        final SerializableStorage loaded = saveToFileAndLoad(storage);

        // Assert
        assertThat(loaded.getAll()).containsExactly(new ResourceAmount(dirt, 1));
        assertThat(storage.getAll()).containsExactlyInAnyOrder(
            new ResourceAmount(dirt, 1),
            new ResourceAmount(deeplyNestedStone, 2)
        );
    }

    @Test
    void shouldKeepResourceAtMaximumLoadableDepth() throws IOException {
        // Arrange
        final ItemResource dirt = new ItemResource(Items.DIRT);
        final ItemResource deeplyNestedStone = stoneWithCustomDataOfDepth(MAX_CUSTOM_DATA_DEPTH);
        final SerializableStorage storage = sut.create(null, () -> {
        });
        storage.insert(dirt, 1, Action.EXECUTE, Actor.EMPTY);
        storage.insert(deeplyNestedStone, 2, Action.EXECUTE, Actor.EMPTY);

        // Act
        final SerializableStorage loaded = saveToFileAndLoad(storage);

        // Assert
        assertThat(loaded.getAll()).containsExactlyInAnyOrder(
            new ResourceAmount(dirt, 1),
            new ResourceAmount(deeplyNestedStone, 2)
        );
    }

    // Mirrors the layout of the storage repository file: root > data > storage ID > resources > resource.
    private SerializableStorage saveToFileAndLoad(final SerializableStorage storage) throws IOException {
        final Codec<SerializableStorage> codec = sut.getMapCodec(() -> {
        }).codec();
        final CompoundTag storages = new CompoundTag();
        storages.put(STORAGE_ID, codec.encodeStart(NbtOps.INSTANCE, storage).getOrThrow());
        final CompoundTag file = new CompoundTag();
        file.put("data", storages);
        final ByteArrayOutputStream written = new ByteArrayOutputStream();
        NbtIo.writeCompressed(file, written);
        final CompoundTag read = NbtIo.readCompressed(
            new ByteArrayInputStream(written.toByteArray()),
            NbtAccounter.unlimitedHeap()
        );
        return codec.parse(NbtOps.INSTANCE, read.getCompound("data").get(STORAGE_ID)).getOrThrow();
    }

    private static ItemResource stoneWithCustomDataOfDepth(final int depth) {
        return new ItemResource(
            Items.STONE,
            DataComponentPatch.builder().set(DataComponents.CUSTOM_DATA, CustomData.of(nestedTag(depth))).build()
        );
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
