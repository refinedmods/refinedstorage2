package com.refinedmods.refinedstorage.api.storage.tracked;

import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.ActorFixtures;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.refinedmods.refinedstorage.api.storage.TestResource.A;
import static com.refinedmods.refinedstorage.api.storage.TestResource.B;
import static com.refinedmods.refinedstorage.api.storage.TestResource.C;
import static org.assertj.core.api.Assertions.assertThat;

class InMemoryTrackedStorageRepositoryTest {
    private InMemoryTrackedStorageRepository sut;

    @BeforeEach
    void setUp() {
        sut = new InMemoryTrackedStorageRepository();
    }

    @Test
    void shouldCollectOnlyRequestedResourcesWhenMoreAreTracked() {
        // Arrange
        sut.update(A, ActorFixtures.ActorFixture1.INSTANCE, 1);
        sut.update(B, ActorFixtures.ActorFixture1.INSTANCE, 2);
        sut.update(C, ActorFixtures.ActorFixture1.INSTANCE, 3);

        // Act
        final Map<ResourceKey, TrackedResource> collected = collect(Set.of(B));

        // Assert
        assertThat(collected).containsOnlyKeys(B);
        assertThat(collected.get(B).getTime()).isEqualTo(2);
    }

    @Test
    void shouldCollectOnlyTrackedResourcesWhenMoreAreRequested() {
        // Arrange
        sut.update(A, ActorFixtures.ActorFixture1.INSTANCE, 1);

        // Act
        final Map<ResourceKey, TrackedResource> collected = collect(Set.of(A, B, C));

        // Assert
        assertThat(collected).containsOnlyKeys(A);
        assertThat(collected.get(A).getTime()).isEqualTo(1);
    }

    @Test
    void shouldCollectOnlyRequestedResourcesThatAreTracked() {
        // Arrange
        sut.update(A, ActorFixtures.ActorFixture1.INSTANCE, 1);
        sut.update(B, ActorFixtures.ActorFixture1.INSTANCE, 2);

        // Act
        final Map<ResourceKey, TrackedResource> fewerRequested = collect(Set.of(C));
        final Map<ResourceKey, TrackedResource> moreRequested = collect(Set.of(B, C, A));

        // Assert
        assertThat(fewerRequested).isEmpty();
        assertThat(moreRequested).containsOnlyKeys(A, B);
    }

    @Test
    void shouldNotCollectResourcesTrackedByOtherActorType() {
        // Arrange
        sut.update(A, ActorFixtures.ActorFixture2.INSTANCE, 1);

        // Act
        final Map<ResourceKey, TrackedResource> collected = collect(Set.of(A));

        // Assert
        assertThat(collected).isEmpty();
    }

    private Map<ResourceKey, TrackedResource> collect(final Set<ResourceKey> resources) {
        final Map<ResourceKey, TrackedResource> collected = new HashMap<>();
        sut.collectTrackedResourcesByActorType(ActorFixtures.ActorFixture1.class, resources, collected::put);
        return collected;
    }
}
