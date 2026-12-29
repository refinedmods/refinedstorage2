package com.refinedmods.refinedstorage.common.storage;

import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.limited.LimitedStorage;
import com.refinedmods.refinedstorage.api.storage.tracked.TrackedResource;
import com.refinedmods.refinedstorage.api.storage.tracked.TrackedStorage;
import com.refinedmods.refinedstorage.common.RefinedStorageApiTest;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.storage.PlayerActor;
import com.refinedmods.refinedstorage.common.api.storage.SerializableStorage;
import com.refinedmods.refinedstorage.common.api.storage.StorageInfo;
import com.refinedmods.refinedstorage.common.api.storage.StorageType;
import com.refinedmods.refinedstorage.common.support.resource.FluidResource;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Comparator;
import java.util.UUID;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.Test;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;
import static org.assertj.core.api.Assertions.assertThat;

@RefinedStorageApiTest
class StorageRepositoryImplTest {
    private static final UUID ITEM_STORAGE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID FLUID_STORAGE_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private static final ItemResource DIRT = new ItemResource(Items.DIRT);
    private static final ItemResource SMALL_STACK_STONE = new ItemResource(
        Items.STONE,
        DataComponentPatch.builder().set(DataComponents.MAX_STACK_SIZE, 8).build()
    );
    private static final ItemResource UNSAVEABLE_STONE = new ItemResource(
        Items.STONE,
        DataComponentPatch.builder().set(DataComponents.MAX_STACK_SIZE, 100).build()
    );
    private static final FluidResource WATER = new FluidResource(Fluids.WATER);
    private static final int MAX_LOADABLE_NBT_DEPTH = 512;
    private static final int STORAGE_FILE_LEVELS_ABOVE_CUSTOM_DATA = 7;
    private static final int MAX_CUSTOM_DATA_DEPTH = MAX_LOADABLE_NBT_DEPTH - STORAGE_FILE_LEVELS_ABOVE_CUSTOM_DATA;

    private static final String SAVED = """
        {
          "11111111-1111-1111-1111-111111111111": {
            type: "refinedstorage:item",
            capacity: 1000L,
            resources: [
              {
                resource: {item: "minecraft:dirt", components: {}},
                amount: 10L,
                changed: {by: "Steve", at: 123L}
              },
              {
                resource: {item: "minecraft:stone", components: {"minecraft:max_stack_size": 8}},
                amount: 20L
              }
            ]
          },
          "22222222-2222-2222-2222-222222222222": {
            type: "refinedstorage:fluid",
            resources: [
              {
                resource: {fluid: "minecraft:water", components: {}},
                amount: 1000L
              }
            ]
          }
        }""";

    @Test
    void shouldLoad() {
        // Act
        final StorageRepositoryImpl sut = load(SAVED);

        // Assert
        final SerializableStorage itemStorage = sut.get(ITEM_STORAGE_ID).orElseThrow();
        assertThat(itemStorage.getType()).isEqualTo(itemType());
        assertThat(itemStorage).isInstanceOfSatisfying(
            LimitedStorage.class,
            limitedStorage -> assertThat(limitedStorage.getCapacity()).isEqualTo(1000)
        );
        assertThat(itemStorage.getAll()).containsExactlyInAnyOrder(
            new ResourceAmount(DIRT, 10),
            new ResourceAmount(SMALL_STACK_STONE, 20)
        );
        final TrackedStorage trackedItemStorage = (TrackedStorage) itemStorage;
        assertThat(trackedItemStorage.findTrackedResourceByActorType(DIRT, PlayerActor.class))
            .get()
            .extracting(TrackedResource::getSourceName, TrackedResource::getTime)
            .containsExactly("Steve", 123L);
        assertThat(trackedItemStorage.findTrackedResourceByActorType(SMALL_STACK_STONE, PlayerActor.class)).isEmpty();

        final SerializableStorage fluidStorage = sut.get(FLUID_STORAGE_ID).orElseThrow();
        assertThat(fluidStorage.getType()).isEqualTo(fluidType());
        assertThat(fluidStorage).isNotInstanceOf(LimitedStorage.class);
        assertThat(fluidStorage.getAll()).containsExactly(new ResourceAmount(WATER, 1000));
    }

    @Test
    void shouldSaveInTheSameFormatAsLoaded() {
        // Arrange
        final StorageRepositoryImpl sut = load(SAVED);

        // Act
        final Tag saved = save(sut);

        // Assert
        assertSaved(saved, SAVED);
    }

    @Test
    void shouldSave() {
        // Arrange
        final StorageRepositoryImpl sut = new StorageRepositoryImpl();
        final SerializableStorage itemStorage = itemType().create(64L, sut::markAsChanged);
        itemStorage.insert(DIRT, 32, Action.EXECUTE, Actor.EMPTY);
        sut.set(ITEM_STORAGE_ID, itemStorage);
        final SerializableStorage fluidStorage = fluidType().create((Long) null, sut::markAsChanged);
        fluidStorage.insert(WATER, 2000, Action.EXECUTE, Actor.EMPTY);
        sut.set(FLUID_STORAGE_ID, fluidStorage);

        // Act
        final Tag saved = save(sut);

        // Assert
        assertSaved(saved, """
            {
              "11111111-1111-1111-1111-111111111111": {
                type: "refinedstorage:item",
                capacity: 64L,
                resources: [{resource: {item: "minecraft:dirt", components: {}}, amount: 32L}]
              },
              "22222222-2222-2222-2222-222222222222": {
                type: "refinedstorage:fluid",
                resources: [{resource: {fluid: "minecraft:water", components: {}}, amount: 2000L}]
              }
            }""");
    }

    @Test
    void shouldLoadAndSaveEmptyRepository() {
        // Act
        final StorageRepositoryImpl sut = load("{}");
        final Tag saved = save(sut);

        // Assert
        assertThat(saved).isEqualTo(new CompoundTag());
    }

    @Test
    void shouldSkipResourceThatCannotBeSaved() {
        // Arrange
        final StorageRepositoryImpl sut = new StorageRepositoryImpl();
        final SerializableStorage itemStorage = itemType().create((Long) null, sut::markAsChanged);
        itemStorage.insert(DIRT, 1, Action.EXECUTE, Actor.EMPTY);
        itemStorage.insert(UNSAVEABLE_STONE, 2, Action.EXECUTE, Actor.EMPTY);
        sut.set(ITEM_STORAGE_ID, itemStorage);
        final SerializableStorage fluidStorage = fluidType().create((Long) null, sut::markAsChanged);
        fluidStorage.insert(WATER, 3, Action.EXECUTE, Actor.EMPTY);
        sut.set(FLUID_STORAGE_ID, fluidStorage);

        // Act
        final Tag saved = save(sut);

        // Assert
        assertSaved(saved, """
            {
              "11111111-1111-1111-1111-111111111111": {
                type: "refinedstorage:item",
                resources: [{resource: {item: "minecraft:dirt", components: {}}, amount: 1L}]
              },
              "22222222-2222-2222-2222-222222222222": {
                type: "refinedstorage:fluid",
                resources: [{resource: {fluid: "minecraft:water", components: {}}, amount: 3L}]
              }
            }""");
        assertThat(itemStorage.getAll()).containsExactlyInAnyOrder(
            new ResourceAmount(DIRT, 1),
            new ResourceAmount(UNSAVEABLE_STONE, 2)
        );
    }

    @Test
    void shouldSkipResourceThatIsNestedTooDeeplyToLoad() throws IOException {
        // Arrange
        final ItemResource deeplyNestedStone = stoneWithCustomDataOfDepth(MAX_CUSTOM_DATA_DEPTH + 1);
        final StorageRepositoryImpl sut = new StorageRepositoryImpl();
        final SerializableStorage itemStorage = itemType().create((Long) null, sut::markAsChanged);
        itemStorage.insert(DIRT, 1, Action.EXECUTE, Actor.EMPTY);
        itemStorage.insert(deeplyNestedStone, 2, Action.EXECUTE, Actor.EMPTY);
        sut.set(ITEM_STORAGE_ID, itemStorage);
        final SerializableStorage fluidStorage = fluidType().create((Long) null, sut::markAsChanged);
        fluidStorage.insert(WATER, 3, Action.EXECUTE, Actor.EMPTY);
        sut.set(FLUID_STORAGE_ID, fluidStorage);

        // Act
        final StorageRepositoryImpl loaded = saveToFileAndLoad(sut);

        // Assert
        assertThat(loaded.get(ITEM_STORAGE_ID).orElseThrow().getAll()).containsExactly(new ResourceAmount(DIRT, 1));
        assertThat(loaded.get(FLUID_STORAGE_ID).orElseThrow().getAll()).containsExactly(new ResourceAmount(WATER, 3));
        assertThat(itemStorage.getAll()).containsExactlyInAnyOrder(
            new ResourceAmount(DIRT, 1),
            new ResourceAmount(deeplyNestedStone, 2)
        );
    }

    @Test
    void shouldKeepResourceAtMaximumLoadableDepth() throws IOException {
        // Arrange
        final ItemResource deeplyNestedStone = stoneWithCustomDataOfDepth(MAX_CUSTOM_DATA_DEPTH);
        final StorageRepositoryImpl sut = new StorageRepositoryImpl();
        final SerializableStorage itemStorage = itemType().create((Long) null, sut::markAsChanged);
        itemStorage.insert(DIRT, 1, Action.EXECUTE, Actor.EMPTY);
        itemStorage.insert(deeplyNestedStone, 2, Action.EXECUTE, Actor.EMPTY);
        sut.set(ITEM_STORAGE_ID, itemStorage);

        // Act
        final StorageRepositoryImpl loaded = saveToFileAndLoad(sut);

        // Assert
        assertThat(loaded.get(ITEM_STORAGE_ID).orElseThrow().getAll()).containsExactlyInAnyOrder(
            new ResourceAmount(DIRT, 1),
            new ResourceAmount(deeplyNestedStone, 2)
        );
    }

    @Test
    void shouldSkipResourceThatCannotBeLoaded() {
        // Act
        final StorageRepositoryImpl sut = load("""
            {
              "11111111-1111-1111-1111-111111111111": {
                type: "refinedstorage:item",
                resources: [
                  {resource: {item: "removedmod:removed_item", components: {}}, amount: 1L},
                  {resource: {item: "minecraft:dirt", components: {}}, amount: 2L}
                ]
              }
            }""");

        // Assert
        assertThat(sut.get(ITEM_STORAGE_ID).orElseThrow().getAll()).containsExactly(new ResourceAmount(DIRT, 2));
    }

    @Test
    void shouldSkipStorageThatCannotBeLoaded() {
        // Act
        final StorageRepositoryImpl sut = load("""
            {
              "11111111-1111-1111-1111-111111111111": {
                type: "removedmod:removed_type",
                resources: [{resource: {item: "minecraft:dirt", components: {}}, amount: 1L}]
              },
              "22222222-2222-2222-2222-222222222222": {
                type: "refinedstorage:fluid",
                resources: [{resource: {fluid: "minecraft:water", components: {}}, amount: 3L}]
              }
            }""");

        // Assert
        assertThat(sut.get(ITEM_STORAGE_ID)).isEmpty();
        assertThat(sut.get(FLUID_STORAGE_ID).orElseThrow().getAll()).containsExactly(new ResourceAmount(WATER, 3));
    }

    @Test
    void shouldRetrieveInfoWithStorageType() {
        // Arrange
        final StorageRepositoryImpl sut = new StorageRepositoryImpl();
        final SerializableStorage itemStorage = itemType().create(64L, sut::markAsChanged);
        itemStorage.insert(DIRT, 32, Action.EXECUTE, Actor.EMPTY);
        sut.set(ITEM_STORAGE_ID, itemStorage);
        final SerializableStorage fluidStorage = fluidType().create((Long) null, sut::markAsChanged);
        fluidStorage.insert(WATER, 2000, Action.EXECUTE, Actor.EMPTY);
        sut.set(FLUID_STORAGE_ID, fluidStorage);

        // Act
        final StorageInfo itemInfo = sut.getInfo(ITEM_STORAGE_ID);
        final StorageInfo fluidInfo = sut.getInfo(FLUID_STORAGE_ID);
        final StorageInfo unknownInfo = sut.getInfo(UUID.randomUUID());

        // Assert
        assertThat(itemInfo).isEqualTo(new StorageInfo(32, 64, itemType()));
        assertThat(fluidInfo).isEqualTo(new StorageInfo(2000, 0, fluidType()));
        assertThat(unknownInfo).isEqualTo(StorageInfo.UNKNOWN);
        assertThat(unknownInfo.type()).isNull();
    }

    private static StorageType itemType() {
        return RefinedStorageApi.INSTANCE.getStorageTypeRegistry().get(createIdentifier("item")).orElseThrow();
    }

    private static StorageType fluidType() {
        return RefinedStorageApi.INSTANCE.getStorageTypeRegistry().get(createIdentifier("fluid")).orElseThrow();
    }

    private static StorageRepositoryImpl load(final String snbt) {
        return StorageRepositoryImpl.TYPE.codec().parse(NbtOps.INSTANCE, parse(snbt)).getOrThrow();
    }

    private static Tag save(final StorageRepositoryImpl repository) {
        return StorageRepositoryImpl.TYPE.codec().encodeStart(NbtOps.INSTANCE, repository).getOrThrow();
    }

    private static StorageRepositoryImpl saveToFileAndLoad(final StorageRepositoryImpl repository)
        throws IOException {
        final CompoundTag file = new CompoundTag();
        file.put("data", save(repository));
        final ByteArrayOutputStream written = new ByteArrayOutputStream();
        NbtIo.writeCompressed(file, written);
        final CompoundTag read = NbtIo.readCompressed(
            new ByteArrayInputStream(written.toByteArray()),
            NbtAccounter.unlimitedHeap()
        );
        return StorageRepositoryImpl.TYPE.codec().parse(NbtOps.INSTANCE, read.get("data")).getOrThrow();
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

    private static void assertSaved(final Tag saved, final String expected) {
        assertThat(sortResources(saved)).isEqualTo(sortResources(parse(expected)));
    }

    private static CompoundTag sortResources(final Tag saved) {
        final CompoundTag repository = (CompoundTag) saved.copy();
        for (final String id : repository.keySet()) {
            final CompoundTag storage = repository.getCompoundOrEmpty(id);
            final ListTag sortedResources = new ListTag();
            storage.getListOrEmpty("resources").stream()
                .sorted(Comparator.comparing(Tag::toString))
                .forEach(sortedResources::add);
            storage.put("resources", sortedResources);
        }
        return repository;
    }

    private static CompoundTag parse(final String snbt) {
        try {
            return TagParser.parseCompoundFully(snbt);
        } catch (final CommandSyntaxException e) {
            throw new IllegalArgumentException(e);
        }
    }
}
