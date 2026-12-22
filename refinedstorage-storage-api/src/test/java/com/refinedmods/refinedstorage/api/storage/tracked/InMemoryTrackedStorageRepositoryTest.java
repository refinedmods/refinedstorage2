package com.refinedmods.refinedstorage.api.storage.tracked;

import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.ActorFixtures.ActorFixture1;
import com.refinedmods.refinedstorage.api.storage.ActorFixtures.ActorFixture2;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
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

    @Nested
    class FindTest {
        @Test
        void shouldNotFindAnythingInEmptyRepository() {
            // Act
            final Optional<TrackedResource> trackedResource =
                sut.findTrackedResourceByActorType(A, ActorFixture1.class);

            // Assert
            assertThat(trackedResource).isEmpty();
        }

        @Test
        void shouldFindTrackedResource() {
            // Arrange
            sut.update(A, ActorFixture1.INSTANCE, 5);

            // Act
            final Optional<TrackedResource> trackedResource =
                sut.findTrackedResourceByActorType(A, ActorFixture1.class);

            // Assert
            assertThat(trackedResource).hasValueSatisfying(tracked -> {
                assertThat(tracked.getSourceName()).isEqualTo("Source1");
                assertThat(tracked.getTime()).isEqualTo(5);
            });
        }

        @Test
        void shouldNotFindResourceThatIsNotTracked() {
            // Arrange
            sut.update(A, ActorFixture1.INSTANCE, 5);

            // Act
            final Optional<TrackedResource> trackedResource =
                sut.findTrackedResourceByActorType(B, ActorFixture1.class);

            // Assert
            assertThat(trackedResource).isEmpty();
        }

        @Test
        void shouldNotFindResourceTrackedByOtherActorType() {
            // Arrange
            sut.update(A, ActorFixture2.INSTANCE, 5);

            // Act
            final Optional<TrackedResource> trackedResource =
                sut.findTrackedResourceByActorType(A, ActorFixture1.class);

            // Assert
            assertThat(trackedResource).isEmpty();
        }
    }

    @Nested
    class UpdateTest {
        @Test
        void shouldUpdateExistingTrackedResource() {
            // Arrange
            sut.update(A, new NamedActor("Raoul"), 5);

            // Act
            sut.update(A, new NamedActor("Klaas"), 10);

            // Assert
            assertThat(sut.findTrackedResourceByActorType(A, NamedActor.class)).hasValueSatisfying(tracked -> {
                assertThat(tracked.getSourceName()).isEqualTo("Klaas");
                assertThat(tracked.getTime()).isEqualTo(10);
            });
        }

        @Test
        void shouldTrackEveryActorTypeSeparately() {
            // Act
            sut.update(A, ActorFixture1.INSTANCE, 5);
            sut.update(A, ActorFixture2.INSTANCE, 10);

            // Assert
            assertThat(sut.findTrackedResourceByActorType(A, ActorFixture1.class)).hasValueSatisfying(tracked -> {
                assertThat(tracked.getSourceName()).isEqualTo("Source1");
                assertThat(tracked.getTime()).isEqualTo(5);
            });
            assertThat(sut.findTrackedResourceByActorType(A, ActorFixture2.class)).hasValueSatisfying(tracked -> {
                assertThat(tracked.getSourceName()).isEqualTo("Source2");
                assertThat(tracked.getTime()).isEqualTo(10);
            });
        }

        @Test
        void shouldTrackEveryResourceSeparately() {
            // Act
            sut.update(A, ActorFixture1.INSTANCE, 5);
            sut.update(B, ActorFixture1.INSTANCE, 10);

            // Assert
            assertThat(sut.findTrackedResourceByActorType(A, ActorFixture1.class))
                .map(TrackedResource::getTime)
                .contains(5L);
            assertThat(sut.findTrackedResourceByActorType(B, ActorFixture1.class))
                .map(TrackedResource::getTime)
                .contains(10L);
        }
    }

    @Nested
    class CollectTest {
        @Test
        void shouldNotReturnAnythingFromEmptyRepository() {
            // Act
            final Map<ResourceKey, TrackedResource> collected = collect(Set.of(A, B));

            // Assert
            assertThat(collected).isEmpty();
        }

        @Test
        void shouldOnlyReturnAskedForResourcesWhenMoreAreTracked() {
            // Arrange
            sut.update(A, ActorFixture1.INSTANCE, 1);
            sut.update(B, ActorFixture1.INSTANCE, 2);
            sut.update(C, ActorFixture1.INSTANCE, 3);

            // Act
            final Map<ResourceKey, TrackedResource> collected = collect(Set.of(B));

            // Assert
            assertThat(collected).containsOnlyKeys(B);
            assertThat(collected.get(B).getTime()).isEqualTo(2);
        }

        @Test
        void shouldOnlyReturnTrackedResourcesWhenMoreAreAskedFor() {
            // Arrange
            sut.update(A, ActorFixture1.INSTANCE, 1);

            // Act
            final Map<ResourceKey, TrackedResource> collected = collect(Set.of(A, B, C));

            // Assert
            assertThat(collected).containsOnlyKeys(A);
            assertThat(collected.get(A).getTime()).isEqualTo(1);
        }

        @Test
        void shouldOnlyReturnAskedForResourcesWhenAsManyAreTracked() {
            // Arrange
            sut.update(A, ActorFixture1.INSTANCE, 1);
            sut.update(B, ActorFixture1.INSTANCE, 2);

            // Act
            final Map<ResourceKey, TrackedResource> collected = collect(Set.of(B, C));

            // Assert
            assertThat(collected).containsOnlyKeys(B);
            assertThat(collected.get(B).getTime()).isEqualTo(2);
        }

        @Test
        void shouldIgnoreAskedForResourcesThatAreNotTracked() {
            // Arrange
            sut.update(A, ActorFixture1.INSTANCE, 1);
            sut.update(B, ActorFixture1.INSTANCE, 2);

            // Act
            final Map<ResourceKey, TrackedResource> askedForLess = collect(Set.of(C));
            final Map<ResourceKey, TrackedResource> askedForMore = collect(Set.of(B, C, A));

            // Assert
            assertThat(askedForLess).isEmpty();
            assertThat(askedForMore).containsOnlyKeys(A, B);
        }

        @Test
        void shouldReturnSameTrackedResourceAsFind() {
            // Arrange
            sut.update(A, ActorFixture1.INSTANCE, 1);
            sut.update(B, ActorFixture1.INSTANCE, 2);

            // Act
            final Map<ResourceKey, TrackedResource> askedForLess = collect(Set.of(A));
            final Map<ResourceKey, TrackedResource> askedForMore = collect(Set.of(A, B, C));

            // Assert
            final TrackedResource expectedA = sut.findTrackedResourceByActorType(A, ActorFixture1.class).orElseThrow();
            final TrackedResource expectedB = sut.findTrackedResourceByActorType(B, ActorFixture1.class).orElseThrow();
            assertThat(askedForLess.get(A)).isSameAs(expectedA);
            assertThat(askedForMore.get(A)).isSameAs(expectedA);
            assertThat(askedForMore.get(B)).isSameAs(expectedB);
        }

        @Test
        void shouldNotReturnResourcesTrackedByOtherActorType() {
            // Arrange
            sut.update(A, ActorFixture2.INSTANCE, 1);

            // Act
            final Map<ResourceKey, TrackedResource> collected = collect(Set.of(A));

            // Assert
            assertThat(collected).isEmpty();
        }

        @Test
        void shouldNotReturnAnythingWhenNothingIsAskedFor() {
            // Arrange
            sut.update(A, ActorFixture1.INSTANCE, 1);

            // Act
            final Map<ResourceKey, TrackedResource> collected = collect(Set.of());

            // Assert
            assertThat(collected).isEmpty();
        }

        private Map<ResourceKey, TrackedResource> collect(final Set<ResourceKey> resources) {
            final Map<ResourceKey, TrackedResource> collected = new HashMap<>();
            sut.collectTrackedResourcesByActorType(ActorFixture1.class, resources, collected::put);
            return collected;
        }
    }

    private record NamedActor(String name) implements Actor {
        @Override
        public String getName() {
            return name;
        }
    }
}
