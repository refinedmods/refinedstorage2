package com.refinedmods.refinedstorage.common.grid;

import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.impl.node.grid.GridOperationsImpl;
import com.refinedmods.refinedstorage.api.network.node.grid.GridExtractMode;
import com.refinedmods.refinedstorage.api.network.node.grid.GridInsertMode;
import com.refinedmods.refinedstorage.api.network.node.grid.GridOperations;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.ExtractableStorage;
import com.refinedmods.refinedstorage.api.storage.InsertableStorage;
import com.refinedmods.refinedstorage.api.storage.limited.LimitedStorageImpl;
import com.refinedmods.refinedstorage.common.MinecraftRegistriesTest;
import com.refinedmods.refinedstorage.common.support.network.component.PlatformStorageNetworkComponent;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@MinecraftRegistriesTest
class FuzzyGridOperationsTest {
    private static final ItemResource PLAIN = new ItemResource(Items.STONE);
    private static final ItemResource NAMED = new ItemResource(Items.STONE, DataComponentPatch.builder()
        .set(DataComponents.CUSTOM_NAME, Component.literal("stone")).build());

    private PlatformStorageNetworkComponent rootStorage;

    @BeforeEach
    void setUp() {
        rootStorage = new PlatformStorageNetworkComponent();
        rootStorage.addSource(new LimitedStorageImpl(100));
        rootStorage.insert(PLAIN, 1, Action.EXECUTE, Actor.EMPTY);
        rootStorage.insert(NAMED, 1, Action.EXECUTE, Actor.EMPTY);
    }

    @Test
    void shouldNotFuzzyExtractOtherResourceAfterExactResourceWasExhaustedByEarlierExtract() {
        // Arrange
        final LimitedStorageImpl destination = new LimitedStorageImpl(100);
        final GridOperations delegate = new GridOperationsImpl(rootStorage, Actor.EMPTY, resource -> 64, 1);
        final FuzzyGridOperations sut = new FuzzyGridOperations(null, rootStorage, delegate);

        // Act
        final boolean firstExtract = sut.extract(PLAIN, GridExtractMode.ENTIRE_RESOURCE, destination);
        final boolean secondExtract = sut.extract(PLAIN, GridExtractMode.HALF_RESOURCE, destination);

        // Assert
        assertThat(firstExtract).isTrue();
        assertThat(secondExtract).isFalse();
        assertThat(rootStorage.get(PLAIN)).isZero();
        assertThat(rootStorage.get(NAMED)).isOne();
        assertThat(destination.getAll()).usingRecursiveFieldByFieldElementComparator()
            .containsExactly(new ResourceAmount(PLAIN, 1));
    }

    @Test
    void shouldTryFuzzyExtractWhenExactResourceWasNeverExtracted() {
        // Arrange
        final RecordingGridOperations delegate = new RecordingGridOperations();
        final FuzzyGridOperations sut = new FuzzyGridOperations(null, rootStorage, delegate);

        // Act
        final boolean result = sut.extract(PLAIN, GridExtractMode.HALF_RESOURCE, null);

        // Assert
        assertThat(result).isFalse();
        assertThat(delegate.attempted).containsExactlyInAnyOrder(PLAIN, PLAIN, NAMED);
    }

    private static class RecordingGridOperations implements GridOperations {
        private final List<ResourceKey> attempted = new ArrayList<>();

        @Override
        public boolean extract(final ResourceKey resource,
                               final GridExtractMode extractMode,
                               final InsertableStorage destination) {
            attempted.add(resource);
            return false;
        }

        @Override
        public boolean insert(final ResourceKey resource,
                              final GridInsertMode insertMode,
                              final ExtractableStorage source) {
            return false;
        }
    }
}
