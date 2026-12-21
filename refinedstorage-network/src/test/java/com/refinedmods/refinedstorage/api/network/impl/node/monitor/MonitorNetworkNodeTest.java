package com.refinedmods.refinedstorage.api.network.impl.node.monitor;

import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.impl.node.AbstractNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.MergedStorageContentsNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.impl.node.NetworkNodeEventManager;
import com.refinedmods.refinedstorage.api.network.node.GraphNetworkComponent;
import com.refinedmods.refinedstorage.api.network.node.MergedBaseNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.MergedNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNode;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetailsChangedEvent;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetailsProvider;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeListener;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeType;
import com.refinedmods.refinedstorage.api.network.node.StorageNetworkNodeDetailsProvider;
import com.refinedmods.refinedstorage.api.network.node.container.NetworkNodeContainer;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.storage.Storage;
import com.refinedmods.refinedstorage.api.storage.composite.PriorityProvider;
import com.refinedmods.refinedstorage.network.test.InjectNetwork;
import com.refinedmods.refinedstorage.network.test.InjectNetworkGraphComponent;
import com.refinedmods.refinedstorage.network.test.NetworkTest;
import com.refinedmods.refinedstorage.network.test.RecordingNetworkNodeListener;
import com.refinedmods.refinedstorage.network.test.SetupNetwork;
import com.refinedmods.refinedstorage.network.test.nodefactory.MonitorNetworkNodeFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.refinedmods.refinedstorage.network.test.fixtures.ResourceFixtures.A;
import static com.refinedmods.refinedstorage.network.test.fixtures.ResourceFixtures.B;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

@NetworkTest
@SetupNetwork
@SetupNetwork(id = "other")
@SetupNetwork(id = "energy", energyStored = 50, energyCapacity = 100)
class MonitorNetworkNodeTest {
    @InjectNetwork
    Network network;

    @InjectNetwork("other")
    Network otherNetwork;

    @InjectNetwork("energy")
    Network energyNetwork;

    MonitorNetworkNode sut;
    MonitorTracker tracker;

    @BeforeEach
    void setUp() {
        sut = new MonitorNetworkNode(MonitorNetworkNodeFactory.TYPE, 0);
        tracker = sut.getTracker();
        sut.setEnergyUsage(5);
        sut.setNetwork(network);
    }

    @Test
    void testInitialState() {
        // Assert
        assertThat(sut.getEnergyUsage()).isEqualTo(5);
        assertThat(tracker.getNodes()).isEmpty();
        assertThat(tracker.getTypes()).isEmpty();
        assertThat(tracker.getTypeId(NetworkNodeWithDetailsAndType.TYPE)).isNull();
        assertThat(tracker.getNodeCount()).isZero();
    }

    @Test
    void shouldTrackNodeAddedToGraph(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNode node = new NetworkNodeWithDetailsAndType();
        final NetworkNodeContainer container = () -> node;

        // Act
        graph.onContainerAdded(container);

        // Assert
        assertThat(tracker.getNodes()).containsExactly(node);
        assertThat(tracker.getNodeCount()).isEqualTo(1);

        final MonitorNodeId id = tracker.getId(node);
        assertThat(id).isNotNull();
        assertThat(tracker.getNode(id)).isSameAs(node);
        assertThat(tracker.getContainer(id)).isSameAs(container);
        assertThat(tracker.getDetailsProvider(id)).isSameAs(node);
    }

    @Test
    void shouldNotReturnAnythingForUnknownId() {
        // Act & assert
        final MonitorNodeId unknownId = MonitorNodeId.create();
        assertThat(tracker.getNode(unknownId)).isNull();
        assertThat(tracker.getContainer(unknownId)).isNull();
        assertThat(tracker.getDetailsProvider(unknownId)).isNull();
        assertThat(tracker.createDetails(unknownId)).isNull();
    }

    @Test
    void shouldCreateDetailsOfTrackedNode(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNodeWithDetailsAndType node = new NetworkNodeWithDetailsAndType();
        node.setEnergyUsage(3);
        node.setActive(true);
        graph.onContainerAdded(() -> node);

        // Act
        final NetworkNodeDetails details = tracker.createDetails(requireId(node));

        // Assert
        assertThat(details).usingRecursiveComparison().isEqualTo(new NetworkNodeDetails(3, true));
    }

    @Test
    void shouldCreateAndMergeDetailsThroughContainer(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNodeWithDetailsAndType node = new NetworkNodeWithDetailsAndType();
        node.setEnergyUsage(3);
        graph.onContainerAdded(new NetworkNodeContainer() {
            @Override
            public NetworkNode getNode() {
                return node;
            }

            @Override
            public NetworkNodeDetails createDetails() {
                return new NetworkNodeDetails(10, true);
            }

            @Override
            public void mergeDetails(final MergedNetworkNodeDetails details) {
                details.getOrCreate(MergedBaseNetworkNodeDetails.ELEMENT).merge(10, true);
            }
        });
        final MonitorNodeId id = requireId(node);

        // Act
        final NetworkNodeDetails details = tracker.createDetails(id);
        final NetworkNodeDetails mergedDetails =
            MergedBaseNetworkNodeDetails.toDetails(tracker.mergeDetails(Set.of(id)));

        // Assert
        assertThat(details).usingRecursiveComparison().isEqualTo(new NetworkNodeDetails(10, true));
        assertThat(mergedDetails).usingRecursiveComparison().isEqualTo(new NetworkNodeDetails(10, true));
    }

    @Test
    void shouldNotTrackSameNodeTwice(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNode node = new NetworkNodeWithDetailsAndType();
        final NetworkNodeContainer container = () -> node;
        final NetworkNodeContainer duplicateContainer = () -> node;

        // Act
        graph.onContainerAdded(container);
        graph.onContainerAdded(duplicateContainer);

        // Assert
        assertThat(tracker.getNodeCount()).isEqualTo(1);
        assertThat(tracker.getNodes(NetworkNodeWithDetailsAndType.TYPE)).containsExactly(node);

        // The container of the first tracking wins.
        final MonitorNodeId id = tracker.getId(node);
        assertThat(id).isNotNull();
        assertThat(tracker.getContainer(id)).isSameAs(container);
        assertThat(tracker.getDetailsProvider(id)).isSameAs(node);
    }

    @Test
    void shouldTrackNodesByType(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNode node1 = new NetworkNodeWithDetailsAndType();
        final NetworkNode node2 = new NetworkNodeWithDetailsAndType();
        final NetworkNode node3 = new NetworkNodeWithDetailsAndType();

        // Act
        graph.onContainerAdded(() -> node1);
        graph.onContainerAdded(() -> node2);
        graph.onContainerAdded(() -> node3);

        // Assert
        assertThat(tracker.getNodes()).containsExactlyInAnyOrder(node1, node2, node3);
        assertThat(tracker.getNodes(NetworkNodeWithDetailsAndType.TYPE)).containsExactlyInAnyOrder(node1, node2, node3);
        assertThat(tracker.getTypes()).containsExactly(NetworkNodeWithDetailsAndType.TYPE);
    }

    @Test
    void shouldTrackTypeById(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNode node = new NetworkNodeWithDetailsAndType();

        // Act
        graph.onContainerAdded(() -> node);

        // Assert
        final MonitorNodeTypeId typeId = tracker.getTypeId(NetworkNodeWithDetailsAndType.TYPE);
        assertThat(typeId).isNotNull();
        assertThat(tracker.getType(typeId)).isSameAs(NetworkNodeWithDetailsAndType.TYPE);
    }

    @Test
    void shouldReuseTypeIdForNodesOfTheSameType(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNode node1 = new NetworkNodeWithDetailsAndType();
        final NetworkNode node2 = new NetworkNodeWithDetailsAndType();
        graph.onContainerAdded(() -> node1);
        final MonitorNodeTypeId typeId = tracker.getTypeId(NetworkNodeWithDetailsAndType.TYPE);

        // Act
        graph.onContainerAdded(() -> node2);

        // Assert
        assertThat(typeId).isNotNull();
        assertThat(tracker.getTypeId(NetworkNodeWithDetailsAndType.TYPE)).isEqualTo(typeId);
    }

    @Test
    void shouldTrackDifferentTypesWithDifferentIds(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNode node = new NetworkNodeWithDetailsAndType(NetworkNodeWithDetailsAndType.TYPE);
        final NetworkNode otherNode = new NetworkNodeWithDetailsAndType(NetworkNodeWithDetailsAndType.OTHER_TYPE);

        // Act
        graph.onContainerAdded(() -> node);
        graph.onContainerAdded(() -> otherNode);

        // Assert
        assertThat(tracker.getTypes()).containsExactlyInAnyOrder(
            NetworkNodeWithDetailsAndType.TYPE,
            NetworkNodeWithDetailsAndType.OTHER_TYPE
        );
        assertThat(tracker.getNodes(NetworkNodeWithDetailsAndType.TYPE)).containsExactly(node);
        assertThat(tracker.getNodes(NetworkNodeWithDetailsAndType.OTHER_TYPE)).containsExactly(otherNode);

        final MonitorNodeTypeId typeId = tracker.getTypeId(NetworkNodeWithDetailsAndType.TYPE);
        final MonitorNodeTypeId otherTypeId = tracker.getTypeId(NetworkNodeWithDetailsAndType.OTHER_TYPE);
        assertThat(typeId).isNotNull();
        assertThat(otherTypeId).isNotNull().isNotEqualTo(typeId);
        assertThat(tracker.getType(typeId)).isSameAs(NetworkNodeWithDetailsAndType.TYPE);
        assertThat(tracker.getType(otherTypeId)).isSameAs(NetworkNodeWithDetailsAndType.OTHER_TYPE);
    }

    @Test
    void shouldNotReturnAnythingForUnknownTypeId() {
        // Act & assert
        assertThat(tracker.getType(MonitorNodeTypeId.create())).isNull();
    }

    @Test
    void shouldNotTrackNodeThatIsNotADetailsProvider(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNode node = new NetworkNodeWithoutDetailsAndType();

        // Act
        graph.onContainerAdded(() -> node);

        // Assert
        assertThat(tracker.getNodes()).isEmpty();
        assertThat(tracker.getNodeCount()).isZero();
        assertThat(tracker.getId(node)).isNull();
        assertThat(tracker.getTypes()).isEmpty();
    }

    @Test
    void shouldStopTrackingRemovedNode(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNode node1 = new NetworkNodeWithDetailsAndType();
        final NetworkNode node2 = new NetworkNodeWithDetailsAndType();
        final NetworkNodeContainer container1 = () -> node1;
        final NetworkNodeContainer container2 = () -> node2;
        graph.onContainerAdded(container1);
        graph.onContainerAdded(container2);
        final MonitorNodeId id1 = tracker.getId(node1);

        // Act
        graph.onContainerRemoved(container1);

        // Assert
        assertThat(tracker.getNodes()).containsExactly(node2);
        assertThat(tracker.getNodes(NetworkNodeWithDetailsAndType.TYPE)).containsExactly(node2);
        assertThat(tracker.getId(node1)).isNull();
        assertThat(id1).isNotNull();
        assertThat(tracker.getNode(id1)).isNull();
        assertThat(tracker.getContainer(id1)).isNull();
        assertThat(tracker.getDetailsProvider(id1)).isNull();

        final MonitorNodeId id2 = tracker.getId(node2);
        assertThat(id2).isNotNull();
        assertThat(tracker.getContainer(id2)).isSameAs(container2);
        assertThat(tracker.getDetailsProvider(id2)).isSameAs(node2);
    }

    @Test
    void shouldRemoveTypeGroupWhenLastNodeOfTypeIsRemoved(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNode node = new NetworkNodeWithDetailsAndType();
        final NetworkNodeContainer container = () -> node;
        graph.onContainerAdded(container);
        final MonitorNodeTypeId typeId = tracker.getTypeId(NetworkNodeWithDetailsAndType.TYPE);
        assertThat(typeId).isNotNull();

        // Act
        graph.onContainerRemoved(container);

        // Assert
        assertThat(tracker.getTypes()).isEmpty();
        assertThat(tracker.getNodes(NetworkNodeWithDetailsAndType.TYPE)).isEmpty();
        assertThat(tracker.getNodeCount()).isZero();
        assertThat(tracker.getTypeId(NetworkNodeWithDetailsAndType.TYPE)).isNull();
        assertThat(tracker.getType(typeId)).isNull();
    }

    @Test
    void shouldKeepTypeIdWhenAnotherNodeOfTypeRemains(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNode node1 = new NetworkNodeWithDetailsAndType();
        final NetworkNode node2 = new NetworkNodeWithDetailsAndType();
        final NetworkNodeContainer container1 = () -> node1;
        graph.onContainerAdded(container1);
        graph.onContainerAdded(() -> node2);
        final MonitorNodeTypeId typeId = tracker.getTypeId(NetworkNodeWithDetailsAndType.TYPE);
        assertThat(typeId).isNotNull();

        // Act
        graph.onContainerRemoved(container1);

        // Assert
        assertThat(tracker.getTypeId(NetworkNodeWithDetailsAndType.TYPE)).isEqualTo(typeId);
        assertThat(tracker.getType(typeId)).isSameAs(NetworkNodeWithDetailsAndType.TYPE);
        assertThat(tracker.getNodes(NetworkNodeWithDetailsAndType.TYPE)).containsExactly(node2);
    }

    @Test
    void shouldIgnoreRemovalOfUntrackedNode(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNode tracked = new NetworkNodeWithDetailsAndType();
        graph.onContainerAdded(() -> tracked);

        // Act
        graph.onContainerRemoved(NetworkNodeWithDetailsAndType::new);

        // Assert
        assertThat(tracker.getNodes()).containsExactly(tracked);
    }

    @Test
    void shouldTrackExistingNodesWhenAttachingToNetwork(
        @InjectNetworkGraphComponent(networkId = "other") final GraphNetworkComponent otherGraph
    ) {
        // Arrange - add nodes to the graph before the monitor attaches to it
        final NetworkNode existing1 = new NetworkNodeWithDetailsAndType();
        final NetworkNode existing2 = new NetworkNodeWithDetailsAndType();
        final NetworkNodeContainer container1 = () -> existing1;
        final NetworkNodeContainer container2 = () -> existing2;
        otherGraph.onContainerAdded(container1);
        otherGraph.onContainerAdded(container2);

        // Act
        sut.setNetwork(otherNetwork);

        // Assert
        assertThat(tracker.getNodes()).containsExactlyInAnyOrder(existing1, existing2);
        assertThat(tracker.getNodes(NetworkNodeWithDetailsAndType.TYPE))
            .containsExactlyInAnyOrder(existing1, existing2);
        final MonitorNodeId id1 = tracker.getId(existing1);
        final MonitorNodeId id2 = tracker.getId(existing2);
        assertThat(id1).isNotNull();
        assertThat(id2).isNotNull();
        assertThat(tracker.getContainer(id1)).isSameAs(container1);
        assertThat(tracker.getContainer(id2)).isSameAs(container2);
        assertThat(tracker.getDetailsProvider(id1)).isSameAs(existing1);
        assertThat(tracker.getDetailsProvider(id2)).isSameAs(existing2);
    }

    @Test
    void shouldStopTrackingAndDetachWhenNetworkIsRemoved(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNode node = new NetworkNodeWithDetailsAndType();
        graph.onContainerAdded(() -> node);
        assertThat(tracker.getNodeCount()).isEqualTo(1);
        final MonitorNodeId id = tracker.getId(node);
        assertThat(id).isNotNull();
        final MonitorNodeTypeId typeId = tracker.getTypeId(NetworkNodeWithDetailsAndType.TYPE);
        assertThat(typeId).isNotNull();

        // Act
        sut.setNetwork(null);

        // Assert
        assertThat(tracker.getNodes()).isEmpty();
        assertThat(tracker.getTypes()).isEmpty();
        assertThat(tracker.getId(node)).isNull();
        assertThat(tracker.getContainer(id)).isNull();
        assertThat(tracker.getDetailsProvider(id)).isNull();
        assertThat(tracker.getTypeId(NetworkNodeWithDetailsAndType.TYPE)).isNull();
        assertThat(tracker.getType(typeId)).isNull();

        // The listener is detached, so the old network is no longer observed.
        graph.onContainerAdded(NetworkNodeWithDetailsAndType::new);
        assertThat(tracker.getNodes()).isEmpty();
    }

    @Test
    void shouldTrackFromNewNetworkAfterNetworkChanges(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph,
        @InjectNetworkGraphComponent(networkId = "other") final GraphNetworkComponent otherGraph
    ) {
        // Arrange
        final NetworkNode oldNode = new NetworkNodeWithDetailsAndType();
        graph.onContainerAdded(() -> oldNode);
        assertThat(tracker.getNodes()).containsExactly(oldNode);
        final MonitorNodeTypeId oldTypeId = tracker.getTypeId(NetworkNodeWithDetailsAndType.TYPE);
        assertThat(oldTypeId).isNotNull();

        // Act
        sut.setNetwork(otherNetwork);

        // Assert
        assertThat(tracker.getNodes()).isEmpty();
        assertThat(tracker.getId(oldNode)).isNull();
        assertThat(tracker.getTypeId(NetworkNodeWithDetailsAndType.TYPE)).isNull();

        // The old network is no longer observed.
        graph.onContainerAdded(NetworkNodeWithDetailsAndType::new);
        assertThat(tracker.getNodes()).isEmpty();

        // The new network is observed.
        final NetworkNode newNode = new NetworkNodeWithDetailsAndType();
        otherGraph.onContainerAdded(() -> newNode);
        assertThat(tracker.getNodes()).containsExactly(newNode);
        final MonitorNodeTypeId newTypeId = tracker.getTypeId(NetworkNodeWithDetailsAndType.TYPE);
        assertThat(newTypeId).isNotNull().isNotEqualTo(oldTypeId);
        assertThat(tracker.getType(newTypeId)).isSameAs(NetworkNodeWithDetailsAndType.TYPE);
        assertThat(tracker.getType(oldTypeId)).isNull();
    }

    @Test
    void shouldNotifyListenerWhenNodeIsTracked(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final RecordingMonitorListener listener = new RecordingMonitorListener();
        tracker.addListener(listener);
        final NetworkNode node = new NetworkNodeWithDetailsAndType(NetworkNodeWithDetailsAndType.TYPE);
        final NetworkNode otherNode = new NetworkNodeWithDetailsAndType(NetworkNodeWithDetailsAndType.OTHER_TYPE);

        // Act
        graph.onContainerAdded(() -> node);
        graph.onContainerAdded(() -> otherNode);

        // Assert
        final MonitorNodeId id = tracker.getId(node);
        final MonitorNodeId otherId = tracker.getId(otherNode);
        final MonitorNodeTypeId typeId = tracker.getTypeId(NetworkNodeWithDetailsAndType.TYPE);
        final MonitorNodeTypeId otherTypeId = tracker.getTypeId(NetworkNodeWithDetailsAndType.OTHER_TYPE);
        assertThat(id).isNotNull();
        assertThat(otherId).isNotNull();
        assertThat(typeId).isNotNull();
        assertThat(otherTypeId).isNotNull();
        assertThat(listener.tracked).containsExactly(
            new TrackedNode(id, typeId),
            new TrackedNode(otherId, otherTypeId)
        );
        assertThat(listener.untracked).isEmpty();
    }

    @Test
    void shouldNotifyListenerWithSameTypeIdForNodesOfSameType(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final RecordingMonitorListener listener = new RecordingMonitorListener();
        tracker.addListener(listener);
        final NetworkNode node1 = new NetworkNodeWithDetailsAndType();
        final NetworkNode node2 = new NetworkNodeWithDetailsAndType();

        // Act
        graph.onContainerAdded(() -> node1);
        graph.onContainerAdded(() -> node2);

        // Assert
        final MonitorNodeTypeId typeId = tracker.getTypeId(NetworkNodeWithDetailsAndType.TYPE);
        assertThat(typeId).isNotNull();
        assertThat(listener.tracked).extracting(TrackedNode::typeId).containsExactly(typeId, typeId);
    }

    @Test
    void shouldNotifyListenerWhenNodeIsUntracked(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNode node = new NetworkNodeWithDetailsAndType();
        final NetworkNodeContainer container = () -> node;
        graph.onContainerAdded(container);
        final MonitorNodeId id = tracker.getId(node);
        assertThat(id).isNotNull();
        final RecordingMonitorListener listener = new RecordingMonitorListener();
        tracker.addListener(listener);

        // Act
        graph.onContainerRemoved(container);

        // Assert
        assertThat(listener.tracked).isEmpty();
        assertThat(listener.untracked).containsExactly(id);
    }

    @Test
    void shouldNotNotifyListenerOfNodeThatIsNotADetailsProvider(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final RecordingMonitorListener listener = new RecordingMonitorListener();
        tracker.addListener(listener);
        final NetworkNode node = new NetworkNodeWithoutDetailsAndType();
        final NetworkNodeContainer container = () -> node;

        // Act
        graph.onContainerAdded(container);
        graph.onContainerRemoved(container);

        // Assert
        assertThat(tracker.getNodes()).isEmpty();
        assertThat(listener.tracked).isEmpty();
        assertThat(listener.untracked).isEmpty();
    }

    @Test
    void shouldNotNotifyListenerOfNodesTrackedBeforeSubscribing(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNode node = new NetworkNodeWithDetailsAndType();
        graph.onContainerAdded(() -> node);

        // Act
        final RecordingMonitorListener listener = new RecordingMonitorListener();
        tracker.addListener(listener);

        // Assert
        assertThat(tracker.getNodes()).containsExactly(node);
        assertThat(listener.tracked).isEmpty();
        assertThat(listener.untracked).isEmpty();
    }

    @Test
    void shouldNotNotifyRemovedListener(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNode node = new NetworkNodeWithDetailsAndType();
        final NetworkNodeContainer container = () -> node;
        final RecordingMonitorListener listener = new RecordingMonitorListener();
        tracker.addListener(listener);
        tracker.removeListener(listener);

        // Act
        graph.onContainerAdded(container);
        graph.onContainerRemoved(container);

        // Assert
        assertThat(listener.tracked).isEmpty();
        assertThat(listener.untracked).isEmpty();
    }

    @Test
    void shouldNotifyListenerWhenNetworkChanges(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph,
        @InjectNetworkGraphComponent(networkId = "other") final GraphNetworkComponent otherGraph
    ) {
        // Arrange
        final NetworkNode oldNode = new NetworkNodeWithDetailsAndType();
        graph.onContainerAdded(() -> oldNode);
        final NetworkNode newNode = new NetworkNodeWithDetailsAndType();
        otherGraph.onContainerAdded(() -> newNode);
        final MonitorNodeId oldId = tracker.getId(oldNode);
        assertThat(oldId).isNotNull();
        final RecordingMonitorListener listener = new RecordingMonitorListener();
        tracker.addListener(listener);

        // Act
        sut.setNetwork(otherNetwork);

        // Assert
        final MonitorNodeId newId = tracker.getId(newNode);
        final MonitorNodeTypeId newTypeId = tracker.getTypeId(NetworkNodeWithDetailsAndType.TYPE);
        assertThat(newId).isNotNull();
        assertThat(newTypeId).isNotNull();
        assertThat(listener.untracked).containsExactly(oldId);
        assertThat(listener.tracked).containsExactly(new TrackedNode(newId, newTypeId));
    }

    @Test
    void shouldNotifyNodeListenerWhenNodeChanges(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNodeWithDetailsAndType node = new NetworkNodeWithDetailsAndType();
        graph.onContainerAdded(() -> node);
        final MonitorNodeId id = tracker.getId(node);
        assertThat(id).isNotNull();
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();

        // Act
        tracker.addNodeListener(id, listener);
        node.setEnergyUsage(3);
        node.setActive(true);

        // Assert
        assertThat(listener.events).containsExactly(
            new NetworkNodeDetailsChangedEvent(3, false),
            new NetworkNodeDetailsChangedEvent(3, true)
        );
    }

    @Test
    void shouldNotNotifyNodeListenerOfChangesBeforeSubscribing(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNodeWithDetailsAndType node = new NetworkNodeWithDetailsAndType();
        graph.onContainerAdded(() -> node);
        final MonitorNodeId id = tracker.getId(node);
        assertThat(id).isNotNull();
        node.setEnergyUsage(3);

        // Act
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        tracker.addNodeListener(id, listener);

        // Assert
        assertThat(listener.events).isEmpty();
    }

    @Test
    void shouldNotNotifyNodeListenerOfChangesInOtherNodes(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNodeWithDetailsAndType node = new NetworkNodeWithDetailsAndType();
        final NetworkNodeWithDetailsAndType otherNode = new NetworkNodeWithDetailsAndType();
        graph.onContainerAdded(() -> node);
        graph.onContainerAdded(() -> otherNode);
        final MonitorNodeId id = tracker.getId(node);
        assertThat(id).isNotNull();
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        tracker.addNodeListener(id, listener);

        // Act
        otherNode.setEnergyUsage(3);
        otherNode.setActive(true);

        // Assert
        assertThat(listener.events).isEmpty();
    }

    @Test
    void shouldIgnoreNodeListenerForUnknownNode(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNodeWithDetailsAndType node = new NetworkNodeWithDetailsAndType();
        graph.onContainerAdded(() -> node);
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();

        // Act
        tracker.addNodeListener(MonitorNodeId.create(), listener);
        node.setEnergyUsage(3);

        // Assert
        assertThat(listener.events).isEmpty();
    }

    @Test
    void shouldRemoveNodeListener(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNodeWithDetailsAndType node = new NetworkNodeWithDetailsAndType();
        graph.onContainerAdded(() -> node);
        final MonitorNodeId id = tracker.getId(node);
        assertThat(id).isNotNull();
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        final RecordingNetworkNodeListener otherListener = new RecordingNetworkNodeListener();
        tracker.addNodeListener(id, listener);
        tracker.addNodeListener(id, otherListener);

        // Act
        tracker.removeNodeListener(id, listener);
        node.setEnergyUsage(3);

        // Assert
        assertThat(listener.events).isEmpty();
        assertThat(otherListener.events).containsExactly(new NetworkNodeDetailsChangedEvent(3, false));
    }

    @Test
    void shouldKeepTrackingRemainingNodeListeners(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNodeWithDetailsAndType node = new NetworkNodeWithDetailsAndType();
        final NetworkNodeContainer container = () -> node;
        graph.onContainerAdded(container);
        final MonitorNodeId id = tracker.getId(node);
        assertThat(id).isNotNull();
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        final RecordingNetworkNodeListener otherListener = new RecordingNetworkNodeListener();
        tracker.addNodeListener(id, listener);
        tracker.addNodeListener(id, otherListener);
        tracker.removeNodeListener(id, listener);

        // Act
        graph.onContainerRemoved(container);
        node.setEnergyUsage(3);

        // Assert
        assertThat(listener.events).isEmpty();
        assertThat(otherListener.events).isEmpty();
    }

    @Test
    void shouldIgnoreRemovalOfNodeListenerThatIsNotListening(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNodeWithDetailsAndType node = new NetworkNodeWithDetailsAndType();
        graph.onContainerAdded(() -> node);
        final MonitorNodeId id = tracker.getId(node);
        assertThat(id).isNotNull();
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        tracker.addNodeListener(id, listener);

        // Act & assert
        assertDoesNotThrow(() -> tracker.removeNodeListener(id, new RecordingNetworkNodeListener()));
        assertDoesNotThrow(() -> tracker.removeNodeListener(MonitorNodeId.create(), listener));

        node.setEnergyUsage(3);
        assertThat(listener.events).containsExactly(new NetworkNodeDetailsChangedEvent(3, false));
    }

    @Test
    void shouldRemoveNodeListenerWhenNodeIsNoLongerMonitored(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNodeWithDetailsAndType node = new NetworkNodeWithDetailsAndType();
        final NetworkNodeContainer container = () -> node;
        graph.onContainerAdded(container);
        final MonitorNodeId id = tracker.getId(node);
        assertThat(id).isNotNull();
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        tracker.addNodeListener(id, listener);

        // Act
        graph.onContainerRemoved(container);
        node.setEnergyUsage(3);

        // Assert
        assertThat(listener.events).isEmpty();
    }

    @Test
    void shouldRemoveNodeListenerWhenNetworkChanges(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNodeWithDetailsAndType node = new NetworkNodeWithDetailsAndType();
        graph.onContainerAdded(() -> node);
        final MonitorNodeId id = tracker.getId(node);
        assertThat(id).isNotNull();
        final RecordingNetworkNodeListener listener = new RecordingNetworkNodeListener();
        tracker.addNodeListener(id, listener);

        // Act
        sut.setNetwork(otherNetwork);
        node.setEnergyUsage(3);

        // Assert
        assertThat(listener.events).isEmpty();
    }

    @Test
    void shouldNotifyListenerOfActivenessChanges() {
        // Arrange
        final RecordingMonitorListener listener = new RecordingMonitorListener();
        tracker.addListener(listener);

        // Act
        sut.setActive(true);
        sut.setActive(false);

        // Assert
        assertThat(listener.activeChanges).containsExactly(true, false);
    }

    @Test
    void shouldNotNotifyRemovedListenerOfActivenessChanges() {
        // Arrange
        final RecordingMonitorListener listener = new RecordingMonitorListener();
        tracker.addListener(listener);
        tracker.removeListener(listener);

        // Act
        sut.setActive(true);

        // Assert
        assertThat(listener.activeChanges).isEmpty();
    }

    @Test
    void shouldReturnZeroTotalEnergyUsageWhenNoNodesAreTracked() {
        // Act & assert
        assertThat(tracker.getTotalEnergyUsage()).isZero();
    }

    @Test
    void shouldCalculateTotalEnergyUsageFromTrackedNodes(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNodeWithDetailsAndType node1 = new NetworkNodeWithDetailsAndType();
        node1.setEnergyUsage(5);
        final NetworkNodeWithDetailsAndType node2 = new NetworkNodeWithDetailsAndType();
        node2.setEnergyUsage(10);

        // Act
        graph.onContainerAdded(() -> node1);
        graph.onContainerAdded(() -> node2);

        // Assert
        assertThat(tracker.getTotalEnergyUsage()).isEqualTo(15);
    }

    @Test
    void shouldIgnoreNodesWithoutDetailsWhenCalculatingTotalEnergyUsage(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNodeWithDetailsAndType node = new NetworkNodeWithDetailsAndType();
        node.setEnergyUsage(5);
        final NetworkNodeWithoutDetailsAndType nodeWithoutDetails = new NetworkNodeWithoutDetailsAndType();

        // Act
        graph.onContainerAdded(() -> node);
        graph.onContainerAdded(() -> nodeWithoutDetails);

        // Assert
        assertThat(tracker.getTotalEnergyUsage()).isEqualTo(5);
    }

    @Test
    void shouldUpdateTotalEnergyUsageWhenNodeEnergyUsageChanges(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNodeWithDetailsAndType node = new NetworkNodeWithDetailsAndType();
        node.setEnergyUsage(5);
        graph.onContainerAdded(() -> node);
        assertThat(tracker.getTotalEnergyUsage()).isEqualTo(5);

        // Act
        node.setEnergyUsage(20);

        // Assert
        assertThat(tracker.getTotalEnergyUsage()).isEqualTo(20);
    }

    @Test
    void shouldReturnZeroTotalEnergyUsageWhenNetworkIsRemoved(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNodeWithDetailsAndType node = new NetworkNodeWithDetailsAndType();
        node.setEnergyUsage(5);
        graph.onContainerAdded(() -> node);

        // Act
        sut.setNetwork(null);

        // Assert
        assertThat(tracker.getTotalEnergyUsage()).isZero();
    }

    @Test
    void shouldReturnEnergyStoredAndCapacityFromNetwork() {
        // Act
        sut.setNetwork(energyNetwork);

        // Assert
        assertThat(tracker.getEnergyStored()).isEqualTo(50);
        assertThat(tracker.getEnergyCapacity()).isEqualTo(100);
    }

    @Test
    void shouldReturnZeroEnergyStoredAndCapacityWhenNoNetwork() {
        // Act
        sut.setNetwork(null);

        // Assert
        assertThat(tracker.getEnergyStored()).isZero();
        assertThat(tracker.getEnergyCapacity()).isZero();
    }

    @Test
    void shouldNotTrackAnyStoragesInitially() {
        // Act & assert
        assertThat(tracker.getStorages()).isEmpty();
    }

    @Test
    void shouldIndexStorageNetworkNodeDetailsProviders(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNodeWithStorageDetails storageNode1 = new NetworkNodeWithStorageDetails();
        final NetworkNodeWithStorageDetails storageNode2 = new NetworkNodeWithStorageDetails();
        final NetworkNodeWithDetailsAndType nonStorageNode = new NetworkNodeWithDetailsAndType();

        // Act
        graph.onContainerAdded(() -> storageNode1);
        graph.onContainerAdded(() -> storageNode2);
        graph.onContainerAdded(() -> nonStorageNode);

        // Assert
        assertThat(tracker.getStorages()).containsExactlyInAnyOrder(storageNode1, storageNode2);
    }

    @Test
    void shouldStopIndexingStorageProviderWhenNodeIsRemoved(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNodeWithStorageDetails storageNode1 = new NetworkNodeWithStorageDetails();
        final NetworkNodeWithStorageDetails storageNode2 = new NetworkNodeWithStorageDetails();
        final NetworkNodeContainer container1 = () -> storageNode1;
        graph.onContainerAdded(container1);
        graph.onContainerAdded(() -> storageNode2);

        // Act
        graph.onContainerRemoved(container1);

        // Assert
        assertThat(tracker.getStorages()).containsExactly(storageNode2);
    }

    @Test
    void shouldStopIndexingStorageProvidersWhenNetworkIsRemoved(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        graph.onContainerAdded(NetworkNodeWithStorageDetails::new);

        // Act
        sut.setNetwork(null);

        // Assert
        assertThat(tracker.getStorages()).isEmpty();
    }

    @Test
    void shouldReturnZeroStoredAndCapacityWhenNoStorageProvidersAreTracked() {
        // Act & assert
        assertThat(tracker.getStored(storage -> true)).isZero();
        assertThat(tracker.getCapacity(storage -> true)).isZero();
    }

    @Test
    void shouldCalculateStoredAndCapacityFromTrackedStorageProviders(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNodeWithStorageDetails storageNode1 = new NetworkNodeWithStorageDetails();
        storageNode1.setStored(10);
        storageNode1.setCapacity(100);
        final NetworkNodeWithStorageDetails storageNode2 = new NetworkNodeWithStorageDetails();
        storageNode2.setStored(20);
        storageNode2.setCapacity(50);

        // Act
        graph.onContainerAdded(() -> storageNode1);
        graph.onContainerAdded(() -> storageNode2);

        // Assert
        assertThat(tracker.getStored(storage -> true)).isEqualTo(30);
        assertThat(tracker.getCapacity(storage -> true)).isEqualTo(150);
    }

    @Test
    void shouldIgnoreNonStorageProvidersWhenCalculatingStoredAndCapacity(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNodeWithStorageDetails storageNode = new NetworkNodeWithStorageDetails();
        storageNode.setStored(10);
        storageNode.setCapacity(100);
        final NetworkNodeWithDetailsAndType nonStorageNode = new NetworkNodeWithDetailsAndType();

        // Act
        graph.onContainerAdded(() -> storageNode);
        graph.onContainerAdded(() -> nonStorageNode);

        // Assert
        assertThat(tracker.getStored(storage -> true)).isEqualTo(10);
        assertThat(tracker.getCapacity(storage -> true)).isEqualTo(100);
    }

    @Test
    void shouldStopCountingStoredAndCapacityForRemovedStorageProvider(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNodeWithStorageDetails storageNode1 = new NetworkNodeWithStorageDetails();
        storageNode1.setStored(10);
        storageNode1.setCapacity(100);
        final NetworkNodeWithStorageDetails storageNode2 = new NetworkNodeWithStorageDetails();
        storageNode2.setStored(20);
        storageNode2.setCapacity(50);
        final NetworkNodeContainer container1 = () -> storageNode1;
        graph.onContainerAdded(container1);
        graph.onContainerAdded(() -> storageNode2);

        // Act
        graph.onContainerRemoved(container1);

        // Assert
        assertThat(tracker.getStored(storage -> true)).isEqualTo(20);
        assertThat(tracker.getCapacity(storage -> true)).isEqualTo(50);
    }

    @Test
    void shouldReturnIdsByType(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNode node1 = new NetworkNodeWithDetailsAndType();
        final NetworkNode node2 = new NetworkNodeWithDetailsAndType();
        final NetworkNode otherNode = new NetworkNodeWithDetailsAndType(NetworkNodeWithDetailsAndType.OTHER_TYPE);

        // Act
        graph.onContainerAdded(() -> node1);
        graph.onContainerAdded(() -> node2);
        graph.onContainerAdded(() -> otherNode);

        // Assert
        assertThat(tracker.getIds(NetworkNodeWithDetailsAndType.TYPE)).containsExactlyInAnyOrder(
            tracker.getId(node1),
            tracker.getId(node2)
        );
        assertThat(tracker.getIds(NetworkNodeWithDetailsAndType.OTHER_TYPE)).containsExactly(tracker.getId(otherNode));
    }

    @Test
    void shouldNotReturnIdsForUnknownType() {
        // Act & assert
        assertThat(tracker.getIds(NetworkNodeWithDetailsAndType.TYPE)).isEmpty();
    }

    @Test
    void shouldCreateEmptyMergedDetailsWithoutNodes() {
        // Act
        final NetworkNodeDetails details = MergedBaseNetworkNodeDetails.toDetails(tracker.mergeDetails(Set.of()));

        // Assert
        assertThat(details).usingRecursiveComparison().isEqualTo(new NetworkNodeDetails(0, false));
    }

    @Test
    void shouldCreateMergedDetails(@InjectNetworkGraphComponent final GraphNetworkComponent graph) {
        // Arrange
        final NetworkNodeWithDetailsAndType node1 = new NetworkNodeWithDetailsAndType();
        node1.setEnergyUsage(3);
        node1.setActive(true);
        final NetworkNodeWithDetailsAndType node2 = new NetworkNodeWithDetailsAndType();
        node2.setEnergyUsage(4);
        node2.setActive(false);
        final NetworkNodeWithDetailsAndType notIncludedNode = new NetworkNodeWithDetailsAndType();
        notIncludedNode.setEnergyUsage(100);
        graph.onContainerAdded(() -> node1);
        graph.onContainerAdded(() -> node2);
        graph.onContainerAdded(() -> notIncludedNode);

        // Act
        final NetworkNodeDetails details = MergedBaseNetworkNodeDetails.toDetails(tracker.mergeDetails(Set.of(
            requireId(node1),
            requireId(node2),
            MonitorNodeId.create()
        )));

        // Assert
        assertThat(details).usingRecursiveComparison().isEqualTo(new NetworkNodeDetails(7, true));
    }

    @Test
    void shouldCreateInactiveMergedDetailsWhenAllNodesAreInactive(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNodeWithDetailsAndType node1 = new NetworkNodeWithDetailsAndType();
        node1.setActive(false);
        final NetworkNodeWithDetailsAndType node2 = new NetworkNodeWithDetailsAndType();
        node2.setActive(false);
        graph.onContainerAdded(() -> node1);
        graph.onContainerAdded(() -> node2);

        // Act
        final NetworkNodeDetails details = MergedBaseNetworkNodeDetails.toDetails(tracker.mergeDetails(Set.of(
            requireId(node1),
            requireId(node2)
        )));

        // Assert
        assertThat(details).usingRecursiveComparison().isEqualTo(new NetworkNodeDetails(0, false));
    }

    @Test
    void shouldMergeStorageContentsWhenAnyNodeHasStorage(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNodeWithStorageDetails storageNode1 = new NetworkNodeWithStorageDetails();
        storageNode1.setStored(8);
        storageNode1.setCapacity(100);
        storageNode1.setContents(List.of(new ResourceAmount(A, 5), new ResourceAmount(B, 3)));
        storageNode1.setActive(true);
        final NetworkNodeWithStorageDetails storageNode2 = new NetworkNodeWithStorageDetails();
        storageNode2.setStored(7);
        storageNode2.setCapacity(50);
        storageNode2.setContents(List.of(new ResourceAmount(A, 7)));
        final NetworkNodeWithDetailsAndType nonStorageNode = new NetworkNodeWithDetailsAndType();
        nonStorageNode.setEnergyUsage(2);
        graph.onContainerAdded(() -> storageNode1);
        graph.onContainerAdded(() -> storageNode2);
        graph.onContainerAdded(() -> nonStorageNode);

        // Act
        final MergedNetworkNodeDetails merged = tracker.mergeDetails(Set.of(
            requireId(storageNode1),
            requireId(storageNode2),
            requireId(nonStorageNode)
        ));

        // Assert
        assertThat(MergedBaseNetworkNodeDetails.toDetails(merged))
            .usingRecursiveComparison()
            .isEqualTo(new NetworkNodeDetails(2, true));
        final MergedStorageContentsNetworkNodeDetails contents = merged.get(
            MergedStorageContentsNetworkNodeDetails.ELEMENT
        );
        assertThat(contents).isNotNull();
        assertThat(contents.getStored()).isEqualTo(15);
        assertThat(contents.getCapacity()).isEqualTo(150);
        assertThat(contents.hasCapacity()).isTrue();
        assertThat(contents.getContents().copyState())
            .usingRecursiveFieldByFieldElementComparator()
            .containsExactlyInAnyOrder(
                new ResourceAmount(A, 12),
                new ResourceAmount(B, 3)
            );
    }

    @Test
    void shouldNotHaveCapacityInMergedStorageContentsWhenAnyStorageHasNoCapacity(
        @InjectNetworkGraphComponent final GraphNetworkComponent graph
    ) {
        // Arrange
        final NetworkNodeWithStorageDetails storageNode1 = new NetworkNodeWithStorageDetails();
        storageNode1.setCapacity(100);
        final NetworkNodeWithStorageDetails storageNode2 = new NetworkNodeWithStorageDetails();
        storageNode2.setHasCapacity(false);
        graph.onContainerAdded(() -> storageNode1);
        graph.onContainerAdded(() -> storageNode2);

        // Act
        final MergedNetworkNodeDetails merged = tracker.mergeDetails(Set.of(
            requireId(storageNode1),
            requireId(storageNode2)
        ));

        // Assert
        final MergedStorageContentsNetworkNodeDetails contents = merged.get(
            MergedStorageContentsNetworkNodeDetails.ELEMENT
        );
        assertThat(contents).isNotNull();
        assertThat(contents.hasCapacity()).isFalse();
    }

    private MonitorNodeId requireId(final NetworkNode node) {
        final MonitorNodeId id = tracker.getId(node);
        assertThat(id).isNotNull();
        return id;
    }

    private record TrackedNode(MonitorNodeId id, MonitorNodeTypeId typeId) {
    }

    private static final class RecordingMonitorListener implements MonitorListener {
        private final List<TrackedNode> tracked = new ArrayList<>();
        private final List<MonitorNodeId> untracked = new ArrayList<>();
        private final List<Boolean> activeChanges = new ArrayList<>();

        @Override
        public void onNodeTracked(final MonitorNodeId id, final MonitorNodeTypeId typeId) {
            tracked.add(new TrackedNode(id, typeId));
        }

        @Override
        public void onNodeUntracked(final MonitorNodeId id) {
            untracked.add(id);
        }

        @Override
        public void onActiveChanged(final boolean newActive) {
            activeChanges.add(newActive);
        }
    }

    private static final class NetworkNodeWithDetailsAndType extends AbstractNetworkNode
        implements NetworkNodeDetailsProvider {
        private static final NetworkNodeType TYPE = new NetworkNodeType() {
        };
        private static final NetworkNodeType OTHER_TYPE = new NetworkNodeType() {
        };

        private final NetworkNodeEventManager eventManager = new NetworkNodeEventManager();
        private final NetworkNodeType type;
        private long energyUsage;

        private NetworkNodeWithDetailsAndType() {
            this(TYPE);
        }

        private NetworkNodeWithDetailsAndType(final NetworkNodeType type) {
            this.type = type;
        }

        private void setEnergyUsage(final long energyUsage) {
            this.energyUsage = energyUsage;
            eventManager.notifyDetailsChanged(energyUsage, isActive());
        }

        @Override
        public long getEnergyUsage() {
            return energyUsage;
        }

        @Override
        protected void onActiveChanged(final boolean newActive) {
            eventManager.notifyDetailsChanged(energyUsage, newActive);
        }

        @Override
        public void addListener(final NetworkNodeListener listener) {
            eventManager.addListener(listener);
        }

        @Override
        public void removeListener(final NetworkNodeListener listener) {
            eventManager.removeListener(listener);
        }

        @Override
        public NetworkNodeType getType() {
            return type;
        }

        @Override
        public NetworkNodeDetails createDetails() {
            return new NetworkNodeDetails(getEnergyUsage(), isActive());
        }

        @Override
        public void mergeDetails(final MergedNetworkNodeDetails details) {
            details.getOrCreate(MergedBaseNetworkNodeDetails.ELEMENT).merge(energyUsage, isActive());
        }
    }

    private static final class NetworkNodeWithStorageDetails extends AbstractNetworkNode
        implements StorageNetworkNodeDetailsProvider {
        private static final NetworkNodeType TYPE = new NetworkNodeType() {
        };

        private final NetworkNodeEventManager eventManager = new NetworkNodeEventManager();
        private long stored;
        private long capacity;
        private boolean hasCapacity = true;
        private List<ResourceAmount> contents = List.of();

        private void setStored(final long stored) {
            this.stored = stored;
        }

        private void setHasCapacity(final boolean hasCapacity) {
            this.hasCapacity = hasCapacity;
        }

        private void setContents(final List<ResourceAmount> contents) {
            this.contents = contents;
        }

        private void setCapacity(final long capacity) {
            this.capacity = capacity;
        }

        @Override
        public long getStored(final Predicate<Storage> storageFilter) {
            return stored;
        }

        @Override
        public long getCapacity(final Predicate<Storage> storageFilter) {
            return capacity;
        }

        @Override
        @Nullable
        public PriorityProvider getPriority() {
            return null;
        }

        @Override
        public long getEnergyUsage() {
            return 0;
        }

        @Override
        public void addListener(final NetworkNodeListener listener) {
            eventManager.addListener(listener);
        }

        @Override
        public void removeListener(final NetworkNodeListener listener) {
            eventManager.removeListener(listener);
        }

        @Override
        public NetworkNodeType getType() {
            return TYPE;
        }

        @Override
        public NetworkNodeDetails createDetails() {
            return new NetworkNodeDetails(getEnergyUsage(), isActive());
        }

        @Override
        public void mergeDetails(final MergedNetworkNodeDetails details) {
            details.getOrCreate(MergedBaseNetworkNodeDetails.ELEMENT).merge(getEnergyUsage(), isActive());
            final MergedStorageContentsNetworkNodeDetails mergedContents = details.getOrCreate(
                MergedStorageContentsNetworkNodeDetails.ELEMENT
            );
            mergedContents.merge(stored, capacity, hasCapacity);
            this.contents.forEach(content -> mergedContents.getContents().add(content));
        }
    }

    private static final class NetworkNodeWithoutDetailsAndType implements NetworkNode {
        @Nullable
        private Network network;

        @Override
        @Nullable
        public Network getNetwork() {
            return network;
        }

        @Override
        public void setNetwork(@Nullable final Network network) {
            this.network = network;
        }
    }
}
