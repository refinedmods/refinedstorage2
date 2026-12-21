package com.refinedmods.refinedstorage.api.network.impl.node;

import com.refinedmods.refinedstorage.api.network.impl.node.externalstorage.ExternalStorageNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.iface.InterfaceNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.security.SecurityDecisionProviderProxyNetworkNode;
import com.refinedmods.refinedstorage.api.network.node.MergedBaseNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.MergedNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetailsChangedEvent;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetailsProvider;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeType;
import com.refinedmods.refinedstorage.api.resource.filter.FilterMode;
import com.refinedmods.refinedstorage.api.storage.AccessMode;
import com.refinedmods.refinedstorage.network.test.RecordingNetworkNodeListener;
import com.refinedmods.refinedstorage.network.test.nodefactory.AbstractNetworkNodeFactory;
import com.refinedmods.refinedstorage.network.test.nodefactory.ConfigurableEnergyNetworkNodeFactory;
import com.refinedmods.refinedstorage.network.test.nodefactory.DetectorNetworkNodeFactory;
import com.refinedmods.refinedstorage.network.test.nodefactory.ExporterNetworkNodeFactory;
import com.refinedmods.refinedstorage.network.test.nodefactory.ExternalStorageNetworkNodeFactory;
import com.refinedmods.refinedstorage.network.test.nodefactory.GridNetworkNodeFactory;
import com.refinedmods.refinedstorage.network.test.nodefactory.ImporterNetworkNodeFactory;
import com.refinedmods.refinedstorage.network.test.nodefactory.InterfaceNetworkNodeFactory;
import com.refinedmods.refinedstorage.network.test.nodefactory.MonitorNetworkNodeFactory;
import com.refinedmods.refinedstorage.network.test.nodefactory.NetworkNodeFactory;
import com.refinedmods.refinedstorage.network.test.nodefactory.PatternProviderNetworkNodeFactory;
import com.refinedmods.refinedstorage.network.test.nodefactory.RelayInputNetworkNodeFactory;
import com.refinedmods.refinedstorage.network.test.nodefactory.StorageNetworkNodeFactory;
import com.refinedmods.refinedstorage.network.test.nodefactory.StorageTransferNetworkNodeFactory;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static com.refinedmods.refinedstorage.network.test.nodefactory.AbstractNetworkNodeFactory.PROPERTY_ACTIVE;
import static com.refinedmods.refinedstorage.network.test.nodefactory.AbstractNetworkNodeFactory.PROPERTY_ENERGY_USAGE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class NetworkNodeDetailsProviderTest {
    private static final StorageConfigurationDetails EMPTY_STORAGE_CONFIGURATION = new StorageConfigurationDetails(
        FilterMode.BLOCK, AccessMode.INSERT_EXTRACT, 0, 0, false
    );
    private static final NetworkNodeType SECURITY_TYPE = new NetworkNodeType() {
    };
    private static final BiConsumer<AbstractNetworkNode, Long> SIMPLE_ENERGY_USAGE_CHANGER =
        (node, energyUsage) -> ((ConfigurableEnergyNetworkNode) node).setEnergyUsage(energyUsage);

    private static Stream<Fixture> fixtures() {
        return Stream.of(
            new Fixture(
                "ConfigurableEnergyNetworkNode",
                ConfigurableEnergyNetworkNodeFactory.TYPE,
                new ConfigurableEnergyNetworkNodeFactory(),
                (node, energyUsage) -> ((ConfigurableEnergyNetworkNode) node).setEnergyUsage(energyUsage),
                NetworkNodeDetails::new
            ),
            new Fixture(
                "StorageNetworkNode",
                StorageNetworkNodeFactory.TYPE,
                new StorageNetworkNodeFactory(),
                (node, energyUsage) -> ((AbstractStorageContainerNetworkNode) node).setBaseEnergyUsage(energyUsage),
                (energyUsage, active) -> new StorageContentsNetworkNodeDetails(energyUsage, active, 0, 0, true,
                    EMPTY_STORAGE_CONFIGURATION, List.of())
            ),
            new Fixture(
                "StorageTransferNetworkNode",
                StorageTransferNetworkNodeFactory.TYPE,
                new StorageTransferNetworkNodeFactory(),
                (node, energyUsage) -> ((AbstractStorageContainerNetworkNode) node).setBaseEnergyUsage(energyUsage),
                NetworkNodeDetails::new
            ),
            new Fixture(
                "ImporterNetworkNode",
                ImporterNetworkNodeFactory.TYPE,
                new ImporterNetworkNodeFactory(),
                SIMPLE_ENERGY_USAGE_CHANGER,
                NetworkNodeDetails::new
            ),
            new Fixture(
                "ExporterNetworkNode",
                ExporterNetworkNodeFactory.TYPE,
                new ExporterNetworkNodeFactory(),
                SIMPLE_ENERGY_USAGE_CHANGER,
                NetworkNodeDetails::new
            ),
            new Fixture(
                "DetectorNetworkNode",
                DetectorNetworkNodeFactory.TYPE,
                new DetectorNetworkNodeFactory(),
                SIMPLE_ENERGY_USAGE_CHANGER,
                NetworkNodeDetails::new
            ),
            new Fixture(
                "PatternProviderNetworkNode",
                PatternProviderNetworkNodeFactory.TYPE,
                new PatternProviderNetworkNodeFactory(),
                SIMPLE_ENERGY_USAGE_CHANGER,
                NetworkNodeDetails::new
            ),
            new Fixture(
                "SecurityDecisionProviderProxyNetworkNode",
                SECURITY_TYPE,
                new AbstractNetworkNodeFactory() {
                    @Override
                    protected AbstractNetworkNode innerCreate(final Map<String, Object> properties) {
                        return new SecurityDecisionProviderProxyNetworkNode(SECURITY_TYPE, getEnergyUsage(properties));
                    }
                },
                SIMPLE_ENERGY_USAGE_CHANGER,
                NetworkNodeDetails::new
            ),
            new Fixture(
                "ExternalStorageNetworkNode",
                ExternalStorageNetworkNodeFactory.TYPE,
                new ExternalStorageNetworkNodeFactory(),
                (node, energyUsage) -> ((ExternalStorageNetworkNode) node).setEnergyUsage(energyUsage),
                (energyUsage, active) -> new StorageContentsNetworkNodeDetails(energyUsage, active, 0, 0, false,
                    EMPTY_STORAGE_CONFIGURATION, List.of())
            ),
            new Fixture(
                "GridNetworkNode",
                GridNetworkNodeFactory.TYPE,
                new GridNetworkNodeFactory(),
                SIMPLE_ENERGY_USAGE_CHANGER,
                NetworkNodeDetails::new
            ),
            new Fixture(
                "RelayInputNetworkNode",
                RelayInputNetworkNodeFactory.TYPE,
                new RelayInputNetworkNodeFactory(),
                SIMPLE_ENERGY_USAGE_CHANGER,
                NetworkNodeDetails::new
            ),
            new Fixture(
                "InterfaceNetworkNode",
                InterfaceNetworkNodeFactory.TYPE,
                new InterfaceNetworkNodeFactory(),
                (node, energyUsage) -> ((InterfaceNetworkNode) node).setEnergyUsage(energyUsage),
                NetworkNodeDetails::new
            ),
            new Fixture(
                "MonitorNetworkNode",
                MonitorNetworkNodeFactory.TYPE,
                new MonitorNetworkNodeFactory(),
                SIMPLE_ENERGY_USAGE_CHANGER,
                NetworkNodeDetails::new
            )
        );
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void shouldExposeItsType(final Fixture fixture) {
        // Arrange
        final AbstractNetworkNode node = fixture.create(3, false);

        // Act & assert
        assertThat(fixture.asDetailsProvider(node).getType()).isEqualTo(fixture.type());
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void shouldCreateDetailsForActiveNode(final Fixture fixture) {
        // Arrange
        final AbstractNetworkNode node = fixture.create(3, true);

        // Act
        final NetworkNodeDetails details = fixture.asDetailsProvider(node).createDetails();

        // Assert
        assertThat(details).usingRecursiveComparison().isEqualTo(fixture.expectedDetails(3, true));
        assertThat(details.getEnergyUsage()).isEqualTo(3);
        assertThat(details.isActive()).isTrue();
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void shouldCreateDetailsForInactiveNode(final Fixture fixture) {
        // Arrange
        final AbstractNetworkNode node = fixture.create(3, false);

        // Act
        final NetworkNodeDetails details = fixture.asDetailsProvider(node).createDetails();

        // Assert
        assertThat(details).usingRecursiveComparison().isEqualTo(fixture.expectedDetails(3, false));
        assertThat(details.getEnergyUsage()).isEqualTo(3);
        assertThat(details.isActive()).isFalse();
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void shouldMergeDetails(final Fixture fixture) {
        // Arrange
        final AbstractNetworkNode activeNode = fixture.create(3, true);
        final AbstractNetworkNode inactiveNode = fixture.create(4, false);
        final MergedNetworkNodeDetails merged = new MergedNetworkNodeDetails();

        // Act
        fixture.asDetailsProvider(activeNode).mergeDetails(merged);
        fixture.asDetailsProvider(inactiveNode).mergeDetails(merged);

        // Assert
        final MergedBaseNetworkNodeDetails base = merged.get(MergedBaseNetworkNodeDetails.ELEMENT);
        assertThat(base).isNotNull();
        assertThat(base.getEnergyUsage()).isEqualTo(7);
        assertThat(base.isActive()).isTrue();
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void shouldMergeInactiveDetails(final Fixture fixture) {
        // Arrange
        final AbstractNetworkNode node = fixture.create(3, false);
        final MergedNetworkNodeDetails merged = new MergedNetworkNodeDetails();

        // Act
        fixture.asDetailsProvider(node).mergeDetails(merged);

        // Assert
        final MergedBaseNetworkNodeDetails base = merged.get(MergedBaseNetworkNodeDetails.ELEMENT);
        assertThat(base).isNotNull();
        assertThat(base.getEnergyUsage()).isEqualTo(3);
        assertThat(base.isActive()).isFalse();
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void shouldNotifyListenerWhenEnergyUsageChanges(final Fixture fixture) {
        // Arrange
        final AbstractNetworkNode node = fixture.create(3, false);
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        fixture.asDetailsProvider(node).addListener(listener);

        // Act
        fixture.changeEnergyUsage(node, 7);

        // Assert
        assertThat(node.getEnergyUsage()).isEqualTo(7);
        assertThat(listener.events).containsExactly(new NetworkNodeDetailsChangedEvent(7, false));
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void shouldNotifyListenerWhenActiveChanges(final Fixture fixture) {
        // Arrange
        final AbstractNetworkNode node = fixture.create(3, false);
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        fixture.asDetailsProvider(node).addListener(listener);

        // Act
        node.setActive(true);
        node.setActive(false);

        // Assert
        assertThat(listener.events).containsExactly(
            new NetworkNodeDetailsChangedEvent(3, true),
            new NetworkNodeDetailsChangedEvent(3, false)
        );
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void shouldNotifyListenerWithLatestEnergyUsageWhenActiveChanges(final Fixture fixture) {
        // Arrange
        final AbstractNetworkNode node = fixture.create(3, false);
        fixture.changeEnergyUsage(node, 20);
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        fixture.asDetailsProvider(node).addListener(listener);

        // Act
        node.setActive(true);

        // Assert
        assertThat(listener.events).containsExactly(new NetworkNodeDetailsChangedEvent(20, true));
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void shouldNotifyMultipleListeners(final Fixture fixture) {
        // Arrange
        final AbstractNetworkNode node = fixture.create(3, false);
        final NetworkNodeDetailsProvider detailsProvider = fixture.asDetailsProvider(node);
        final RecordingNetworkNodeListener listener1 = new RecordingNetworkNodeListener();
        final RecordingNetworkNodeListener listener2 = new RecordingNetworkNodeListener();
        detailsProvider.addListener(listener1);
        detailsProvider.addListener(listener2);

        // Act
        fixture.changeEnergyUsage(node, 11);

        // Assert
        assertThat(listener1.events).containsExactly(new NetworkNodeDetailsChangedEvent(11, false));
        assertThat(listener2.events).containsExactly(new NetworkNodeDetailsChangedEvent(11, false));
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void shouldNotNotifyRemovedListener(final Fixture fixture) {
        // Arrange
        final AbstractNetworkNode node = fixture.create(3, false);
        final NetworkNodeDetailsProvider detailsProvider = fixture.asDetailsProvider(node);
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        detailsProvider.addListener(listener);
        detailsProvider.removeListener(listener);

        // Act
        fixture.changeEnergyUsage(node, 9);
        node.setActive(true);

        // Assert
        assertThat(listener.events).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void shouldKeepNotifyingRemainingListenersAfterOneIsRemoved(final Fixture fixture) {
        // Arrange
        final AbstractNetworkNode node = fixture.create(3, false);
        final NetworkNodeDetailsProvider detailsProvider = fixture.asDetailsProvider(node);
        final RecordingNetworkNodeListener listener1 = new RecordingNetworkNodeListener();
        final RecordingNetworkNodeListener listener2 = new RecordingNetworkNodeListener();
        detailsProvider.addListener(listener1);
        detailsProvider.addListener(listener2);
        detailsProvider.removeListener(listener1);

        // Act
        fixture.changeEnergyUsage(node, 13);

        // Assert
        assertThat(listener1.events).isEmpty();
        assertThat(listener2.events).containsExactly(new NetworkNodeDetailsChangedEvent(13, false));
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void shouldIgnoreRemovalOfListenerThatIsNotListening(final Fixture fixture) {
        // Arrange
        final AbstractNetworkNode node = fixture.create(3, false);
        final NetworkNodeDetailsProvider detailsProvider = fixture.asDetailsProvider(node);
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();

        // Act & assert
        assertDoesNotThrow(() -> detailsProvider.removeListener(listener));
    }

    private record Fixture(
        String label,
        NetworkNodeType type,
        NetworkNodeFactory factory,
        BiConsumer<AbstractNetworkNode, Long> energyUsageChanger,
        BiFunction<Long, Boolean, NetworkNodeDetails> expectedDetailsFactory
    ) {
        @Override
        public String toString() {
            return label;
        }

        AbstractNetworkNode create(final long energyUsage, final boolean active) {
            return (AbstractNetworkNode) factory.create(Map.of(
                PROPERTY_ENERGY_USAGE, energyUsage,
                PROPERTY_ACTIVE, active
            ));
        }

        NetworkNodeDetailsProvider asDetailsProvider(final AbstractNetworkNode node) {
            return (NetworkNodeDetailsProvider) node;
        }

        void changeEnergyUsage(final AbstractNetworkNode node, final long newEnergyUsage) {
            energyUsageChanger.accept(node, newEnergyUsage);
        }

        NetworkNodeDetails expectedDetails(final long energyUsage, final boolean active) {
            return expectedDetailsFactory.apply(energyUsage, active);
        }
    }
}
