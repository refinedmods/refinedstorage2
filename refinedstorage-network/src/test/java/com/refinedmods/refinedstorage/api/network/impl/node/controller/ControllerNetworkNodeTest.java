package com.refinedmods.refinedstorage.api.network.impl.node.controller;

import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.impl.energy.EnergyStorageImpl;
import com.refinedmods.refinedstorage.api.network.impl.node.EnergyChangedEvent;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.network.test.AddNetworkNode;
import com.refinedmods.refinedstorage.network.test.NetworkTest;
import com.refinedmods.refinedstorage.network.test.RecordingNetworkNodeListener;
import com.refinedmods.refinedstorage.network.test.SetupNetwork;
import com.refinedmods.refinedstorage.network.test.nodefactory.ControllerNetworkNodeFactory;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;

@NetworkTest
@SetupNetwork
class ControllerNetworkNodeTest {
    private static final int ENERGY_CHANGE_NOTIFICATION_INTERVAL = 5;

    @AddNetworkNode
    ControllerNetworkNode sut;

    @Test
    void testInitialState() {
        // Assert
        assertThat(sut.getEnergyUsage()).isZero();
        assertThat(sut.getCapacity()).isZero();
        assertThat(sut.getActualCapacity()).isZero();
        assertThat(sut.getStored()).isZero();
        assertThat(sut.getActualStored()).isZero();
    }

    @Test
    void shouldCreateDetails() {
        // Act
        final NetworkNodeDetails details = sut.createDetails();

        // Assert
        assertThat(sut.getType()).isEqualTo(ControllerNetworkNodeFactory.TYPE);
        assertThat(details).usingRecursiveComparison().isEqualTo(new NetworkNodeDetails(0, true));
    }

    @Test
    void shouldNotifyDetailsListenerWhenEnergyChanges() {
        // Arrange
        final EnergyStorageImpl energyStorage = new EnergyStorageImpl(100);
        sut.setEnergyStorage(energyStorage);
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        sut.addListener(listener);

        // Act
        energyStorage.receive(10, Action.EXECUTE);
        doWorkUntilNotified();

        // Assert
        assertThat(listener.events).containsExactly(new EnergyChangedEvent(10, 100));
    }

    @Test
    void shouldNotNotifyDetailsListenerWhenEnergyDoesNotChange() {
        // Arrange
        final EnergyStorageImpl energyStorage = new EnergyStorageImpl(100);
        energyStorage.receive(10, Action.EXECUTE);
        sut.setEnergyStorage(energyStorage);
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        sut.addListener(listener);
        doWorkUntilNotified();
        listener.events.clear();

        // Act
        doWorkUntilNotified();

        // Assert
        assertThat(listener.events).isEmpty();
    }

    @Test
    void shouldNotNotifyRemovedDetailsListenerWhenEnergyChanges() {
        // Arrange
        final EnergyStorageImpl energyStorage = new EnergyStorageImpl(100);
        sut.setEnergyStorage(energyStorage);
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        sut.addListener(listener);
        sut.removeListener(listener);

        // Act
        energyStorage.receive(10, Action.EXECUTE);
        doWorkUntilNotified();

        // Assert
        assertThat(listener.events).isEmpty();
    }

    @Test
    void shouldNotifyNewDetailsListenerWhenEnergyReturnsToLastNotifiedValue() {
        // Arrange
        final EnergyStorageImpl energyStorage = new EnergyStorageImpl(100);
        energyStorage.receive(10, Action.EXECUTE);
        sut.setEnergyStorage(energyStorage);
        final RecordingNetworkNodeListener oldListener = new RecordingNetworkNodeListener();
        sut.addListener(oldListener);
        doWorkUntilNotified();
        sut.removeListener(oldListener);
        energyStorage.extract(5, Action.EXECUTE);
        doWorkUntilNotified();
        final RecordingNetworkNodeListener newListener = new RecordingNetworkNodeListener();
        sut.addListener(newListener);

        // Act
        energyStorage.receive(5, Action.EXECUTE);
        doWorkUntilNotified();

        // Assert
        assertThat(newListener.events).containsExactly(new EnergyChangedEvent(10, 100));
    }

    private void doWorkUntilNotified() {
        for (int i = 0; i < ENERGY_CHANGE_NOTIFICATION_INTERVAL; ++i) {
            sut.doWork();
        }
    }

    @Test
    void testStoredAndCapacityWhenInactive() {
        // Arrange
        final EnergyStorageImpl energyStorage = new EnergyStorageImpl(100);
        energyStorage.receive(10, Action.EXECUTE);
        sut.setEnergyStorage(energyStorage);

        sut.setActive(false);

        // Act
        final long stored = sut.getStored();
        final long actualStored = sut.getActualStored();
        final long capacity = sut.getCapacity();
        final long actualCapacity = sut.getActualCapacity();

        // Assert
        assertThat(stored).isZero();
        assertThat(actualStored).isEqualTo(10);
        assertThat(capacity).isZero();
        assertThat(actualCapacity).isEqualTo(100);
    }

    private static Stream<Arguments> getStoredAndExpectedState() {
        return Stream.of(
            Arguments.of(0, ControllerEnergyState.OFF),
            Arguments.of(1, ControllerEnergyState.NEARLY_OFF),
            Arguments.of(29, ControllerEnergyState.NEARLY_OFF),
            Arguments.of(30, ControllerEnergyState.NEARLY_ON),
            Arguments.of(39, ControllerEnergyState.NEARLY_ON),
            Arguments.of(40, ControllerEnergyState.ON),
            Arguments.of(50, ControllerEnergyState.ON),
            Arguments.of(100, ControllerEnergyState.ON)
        );
    }

    @ParameterizedTest
    @MethodSource("getStoredAndExpectedState")
    void testCalculatingStates(final long stored, final ControllerEnergyState expectedState) {
        // Arrange
        final EnergyStorageImpl energyStorage = new EnergyStorageImpl(100);
        energyStorage.receive(stored, Action.EXECUTE);
        sut.setEnergyStorage(energyStorage);

        // Act
        final ControllerEnergyState state = sut.getState();

        // Assert
        assertThat(state).isEqualTo(expectedState);
    }

    @Test
    void testEnergyStateShouldBeOffWhenInactive() {
        // Arrange
        final EnergyStorageImpl energyStorage = new EnergyStorageImpl(100);
        energyStorage.receive(50, Action.EXECUTE);
        sut.setEnergyStorage(energyStorage);
        sut.setActive(false);

        // Act
        final ControllerEnergyState state = sut.getState();

        // Assert
        assertThat(state).isEqualTo(ControllerEnergyState.OFF);
    }

    @Test
    void shouldExtractEnergy() {
        // Arrange
        final EnergyStorageImpl energyStorage = new EnergyStorageImpl(100);
        energyStorage.receive(10, Action.EXECUTE);
        sut.setEnergyStorage(energyStorage);

        // Act
        final long extracted = sut.extract(20);

        // Assert
        assertThat(extracted).isEqualTo(10);
        assertThat(sut.getCapacity()).isEqualTo(100);
        assertThat(sut.getActualCapacity()).isEqualTo(100);
        assertThat(sut.getStored()).isZero();
        assertThat(sut.getActualStored()).isZero();
    }

    @Test
    void shouldNotExtractEnergyWithoutEnergyStorage() {
        // Act
        final long extracted = sut.extract(20);

        // Assert
        assertThat(extracted).isZero();
        assertThat(sut.getCapacity()).isZero();
        assertThat(sut.getActualCapacity()).isZero();
        assertThat(sut.getStored()).isZero();
        assertThat(sut.getActualStored()).isZero();
    }
}
