package com.refinedmods.refinedstorage.api.network.impl.node.relay;

import com.refinedmods.refinedstorage.api.autocrafting.Pattern;
import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.autocrafting.AutocraftingNetworkComponent;
import com.refinedmods.refinedstorage.api.network.impl.node.EnergyChangedEvent;
import com.refinedmods.refinedstorage.api.network.impl.node.StorageContentsChangedEvent;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.filter.FilterMode;
import com.refinedmods.refinedstorage.api.storage.AccessMode;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.StorageImpl;
import com.refinedmods.refinedstorage.network.test.AddNetworkNode;
import com.refinedmods.refinedstorage.network.test.InjectNetworkAutocraftingComponent;
import com.refinedmods.refinedstorage.network.test.InjectNetworkStorageComponent;
import com.refinedmods.refinedstorage.network.test.NetworkTest;
import com.refinedmods.refinedstorage.network.test.RecordingNetworkNodeListener;
import com.refinedmods.refinedstorage.network.test.SetupNetwork;

import java.util.Set;

import org.junit.jupiter.api.Test;

import static com.refinedmods.refinedstorage.api.network.impl.node.relay.RelayNetworkNodeTest.addPattern;
import static com.refinedmods.refinedstorage.network.test.fixtures.ResourceFixtures.A;
import static com.refinedmods.refinedstorage.network.test.fixtures.ResourceFixtures.B;
import static com.refinedmods.refinedstorage.network.test.fixtures.ResourceFixtures.C;
import static com.refinedmods.refinedstorage.network.test.nodefactory.AbstractNetworkNodeFactory.PROPERTY_ACTIVE;
import static org.assertj.core.api.Assertions.assertThat;

@NetworkTest
@SetupNetwork(id = "input", energyStored = 100, energyCapacity = 200)
@SetupNetwork(id = "output", setupEnergy = false)
class RelayDetailsNetworkNodeTest {
    private static final int ENERGY_CHANGE_NOTIFICATION_INTERVAL = 5;

    @SuppressWarnings("DefaultAnnotationParam")
    @AddNetworkNode(properties = {
        @AddNetworkNode.Property(key = PROPERTY_ACTIVE, boolValue = false)
    }, networkId = "input")
    private RelayInputNetworkNode input;

    @AddNetworkNode(networkId = "output")
    private RelayOutputNetworkNode output;

    @Test
    void shouldCreateDetailsWithoutOutputNode() {
        // Arrange
        input.setActive(true);

        // Act
        final NetworkNodeDetails details = input.createDetails();

        // Assert
        assertThat(details).isNotInstanceOf(RelayNetworkNodeDetails.class);
        assertThat(details.isActive()).isTrue();
    }

    @Test
    void shouldCreateDetailsWhenNothingIsPassed(
        @InjectNetworkStorageComponent(networkId = "input") final StorageNetworkComponent inputStorage,
        @InjectNetworkAutocraftingComponent(networkId = "input") final AutocraftingNetworkComponent inputAutocrafting
    ) {
        // Arrange
        input.setActive(true);
        input.setOutputNode(output);
        inputStorage.addSource(new StorageImpl());
        inputStorage.insert(A, 10, Action.EXECUTE, Actor.EMPTY);
        addPattern(inputAutocrafting, A);

        // Act
        final NetworkNodeDetails details = input.createDetails();

        // Assert
        assertThat(details).isInstanceOfSatisfying(RelayNetworkNodeDetails.class, relayDetails -> {
            assertThat(relayDetails.getEnergyStored()).isZero();
            assertThat(relayDetails.getEnergyCapacity()).isZero();
            assertThat(relayDetails.getExposedStored()).isZero();
            assertThat(relayDetails.getExposedResources()).isEmpty();
            assertThat(relayDetails.getExposedPatterns()).isEmpty();
        });
    }

    @Test
    void shouldCreateDetailsWithExposedComponents(
        @InjectNetworkStorageComponent(networkId = "input") final StorageNetworkComponent inputStorage,
        @InjectNetworkAutocraftingComponent(networkId = "input") final AutocraftingNetworkComponent inputAutocrafting
    ) {
        // Arrange
        input.setActive(true);
        input.setOutputNode(output);
        input.setFilters(Set.of(B));
        input.setFilterMode(FilterMode.BLOCK);
        inputStorage.addSource(new StorageImpl());
        inputStorage.insert(A, 10, Action.EXECUTE, Actor.EMPTY);
        inputStorage.insert(B, 5, Action.EXECUTE, Actor.EMPTY);
        inputStorage.insert(C, 3, Action.EXECUTE, Actor.EMPTY);
        addPattern(inputAutocrafting, A);
        addPattern(inputAutocrafting, B);

        // Act
        input.setComponentTypes(Set.of(
            RelayComponentType.ENERGY,
            RelayComponentType.STORAGE,
            RelayComponentType.AUTOCRAFTING
        ));
        final NetworkNodeDetails details = input.createDetails();

        // Assert
        assertThat(details).isInstanceOfSatisfying(RelayNetworkNodeDetails.class, relayDetails -> {
            assertThat(relayDetails.isActive()).isTrue();
            assertThat(relayDetails.getEnergyStored()).isEqualTo(100);
            assertThat(relayDetails.getEnergyCapacity()).isEqualTo(200);
            assertThat(relayDetails.getExposedStored()).isEqualTo(13);
            assertThat(relayDetails.getExposedResources()).usingRecursiveFieldByFieldElementComparator()
                .containsExactlyInAnyOrder(new ResourceAmount(A, 10), new ResourceAmount(C, 3));
            assertThat(relayDetails.getExposedPatterns())
                .flatExtracting(pattern -> pattern.layout().outputs())
                .extracting(ResourceAmount::resource)
                .containsExactly(A);
        });
    }

    @Test
    void shouldSortExposedPatternsById(
        @InjectNetworkAutocraftingComponent(networkId = "input") final AutocraftingNetworkComponent inputAutocrafting
    ) {
        // Arrange
        input.setActive(true);
        input.setOutputNode(output);
        addPattern(inputAutocrafting, A);
        addPattern(inputAutocrafting, B);
        addPattern(inputAutocrafting, C);
        input.setComponentTypes(Set.of(RelayComponentType.AUTOCRAFTING));

        // Act
        final NetworkNodeDetails details = input.createDetails();

        // Assert
        assertThat(details).isInstanceOfSatisfying(RelayNetworkNodeDetails.class, relayDetails ->
            assertThat(relayDetails.getExposedPatterns()).extracting(Pattern::id).isSorted());
    }

    @Test
    void shouldNotifyListenerWhenExposedResourceChanges(
        @InjectNetworkStorageComponent(networkId = "input") final StorageNetworkComponent inputStorage
    ) {
        // Arrange
        input.setActive(true);
        input.setOutputNode(output);
        input.setFilters(Set.of(B));
        input.setFilterMode(FilterMode.BLOCK);
        inputStorage.addSource(new StorageImpl());
        inputStorage.insert(A, 10, Action.EXECUTE, Actor.EMPTY);
        input.setComponentTypes(Set.of(RelayComponentType.STORAGE));
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        input.addListener(listener);

        // Act
        inputStorage.insert(A, 5, Action.EXECUTE, Actor.EMPTY);
        inputStorage.insert(B, 5, Action.EXECUTE, Actor.EMPTY);
        inputStorage.extract(A, 3, Action.EXECUTE, Actor.EMPTY);

        // Assert
        assertThat(listener.events).containsExactly(
            new StorageContentsChangedEvent(A, 5, 15, 0),
            new StorageContentsChangedEvent(A, -3, 12, 0)
        );
    }

    @Test
    void shouldNotNotifyListenerWhenStorageIsNotPassed(
        @InjectNetworkStorageComponent(networkId = "input") final StorageNetworkComponent inputStorage
    ) {
        // Arrange
        input.setActive(true);
        input.setOutputNode(output);
        inputStorage.addSource(new StorageImpl());
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        input.addListener(listener);

        // Act
        inputStorage.insert(A, 5, Action.EXECUTE, Actor.EMPTY);

        // Assert
        assertThat(listener.events).isEmpty();
    }

    @Test
    void shouldNotifyListenerWhenExposedStorageResetsBecauseFiltersChange() {
        // Arrange
        input.setActive(true);
        input.setOutputNode(output);
        input.setComponentTypes(Set.of(RelayComponentType.STORAGE));
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        input.addListener(listener);

        // Act
        input.setFilters(Set.of(A));

        // Assert
        assertThat(listener.events).contains(new RelayStorageResetEvent());
    }

    @Test
    void shouldNotifyListenerWhenExposedStorageResetsBecauseStorageIsPassed() {
        // Arrange
        input.setActive(true);
        input.setOutputNode(output);
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        input.addListener(listener);

        // Act
        input.updateComponentType(RelayComponentType.STORAGE, true);

        // Assert
        assertThat(listener.events).contains(new RelayStorageResetEvent());
    }

    @Test
    void shouldNotNotifyListenerWhenOtherSettingsChange(
        @InjectNetworkAutocraftingComponent(networkId = "input") final AutocraftingNetworkComponent inputAutocrafting
    ) {
        // Arrange
        input.setActive(true);
        input.setOutputNode(output);
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        input.addListener(listener);

        // Act
        input.updateComponentType(RelayComponentType.SECURITY, true);
        input.updateComponentType(RelayComponentType.AUTOCRAFTING, true);
        input.setAccessMode(AccessMode.INSERT);
        input.setInsertPriority(1);
        input.setExtractPriority(2);
        addPattern(inputAutocrafting, A);

        // Assert
        assertThat(listener.events).isEmpty();
    }

    @Test
    void shouldNotifyListenerWhenPassedEnergyChanges() {
        // Arrange
        input.setActive(true);
        input.setOutputNode(output);
        input.setComponentTypes(Set.of(RelayComponentType.ENERGY));
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        input.addListener(listener);

        // Act
        doWorkUntilNotified();
        output.extract(10);
        doWorkUntilNotified();

        // Assert
        assertThat(listener.events).containsExactly(
            new EnergyChangedEvent(100, 200),
            new EnergyChangedEvent(90, 200)
        );
    }

    @Test
    void shouldNotNotifyListenerWhenPassedEnergyDoesNotChange() {
        // Arrange
        input.setActive(true);
        input.setOutputNode(output);
        input.setComponentTypes(Set.of(RelayComponentType.ENERGY));
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        input.addListener(listener);
        doWorkUntilNotified();
        listener.events.clear();

        // Act
        doWorkUntilNotified();

        // Assert
        assertThat(listener.events).isEmpty();
    }

    @Test
    void shouldNotNotifyOldOutputNodeChanges(
        @InjectNetworkStorageComponent(networkId = "input") final StorageNetworkComponent inputStorage
    ) {
        // Arrange
        input.setActive(true);
        input.setOutputNode(output);
        inputStorage.addSource(new StorageImpl());
        input.setComponentTypes(Set.of(RelayComponentType.STORAGE));
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        input.addListener(listener);

        // Act
        input.setOutputNode(null);
        inputStorage.insert(A, 5, Action.EXECUTE, Actor.EMPTY);

        // Assert
        assertThat(listener.events).isEmpty();
    }

    private void doWorkUntilNotified() {
        for (int i = 0; i < ENERGY_CHANGE_NOTIFICATION_INTERVAL; ++i) {
            input.doWork();
        }
    }
}
