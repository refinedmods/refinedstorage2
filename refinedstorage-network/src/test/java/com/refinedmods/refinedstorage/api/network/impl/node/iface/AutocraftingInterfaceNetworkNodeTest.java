package com.refinedmods.refinedstorage.api.network.impl.node.iface;

import com.refinedmods.refinedstorage.api.autocrafting.calculation.CancellationToken;
import com.refinedmods.refinedstorage.api.autocrafting.task.Task;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.autocrafting.AutocraftingNetworkComponent;
import com.refinedmods.refinedstorage.api.network.impl.node.patternprovider.PatternProviderNetworkNode;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.StorageImpl;
import com.refinedmods.refinedstorage.network.test.AddNetworkNode;
import com.refinedmods.refinedstorage.network.test.InjectNetworkAutocraftingComponent;
import com.refinedmods.refinedstorage.network.test.InjectNetworkStorageComponent;
import com.refinedmods.refinedstorage.network.test.NetworkTest;
import com.refinedmods.refinedstorage.network.test.SetupNetwork;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.refinedmods.refinedstorage.api.autocrafting.PatternBuilder.pattern;
import static com.refinedmods.refinedstorage.network.test.fixtures.ResourceFixtures.A;
import static com.refinedmods.refinedstorage.network.test.fixtures.ResourceFixtures.B;
import static com.refinedmods.refinedstorage.network.test.fixtures.ResourceFixtures.C;
import static org.assertj.core.api.Assertions.assertThat;

@NetworkTest
@SetupNetwork
class AutocraftingInterfaceNetworkNodeTest {
    @AddNetworkNode
    InterfaceNetworkNode sut;

    @AddNetworkNode
    InterfaceNetworkNode otherInterface;

    @AddNetworkNode
    PatternProviderNetworkNode patternProvider;

    private InterfaceExportStateImpl exportState;
    private InterfaceExportStateImpl otherInterfaceExportState;

    @BeforeEach
    void setUp() {
        exportState = new InterfaceExportStateImpl(2);
        sut.setTransferQuotaProvider(_ -> 10);
        sut.setExportState(exportState);
        otherInterfaceExportState = new InterfaceExportStateImpl(2);
        otherInterface.setTransferQuotaProvider(_ -> 10);
        otherInterface.setExportState(otherInterfaceExportState);
    }

    @Test
    void shouldNotAutocraftMissingResourcesByDefault(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        patternProvider.tryUpdatePattern(1, pattern().output(A, 1).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());

        exportState.setRequestedResource(0, A, 20);

        // Act
        sut.doWork();

        // Assert
        assertThat(exportState.getExportedResource(0)).isNull();
        assertThat(exportState.getExportedAmount(0)).isZero();
        assertThat(sut.getLastResult(0)).isEqualTo(InterfaceTransferResult.RESOURCE_MISSING);
        assertThat(storage.getAll()).isEmpty();
        assertThat(patternProvider.getTasks()).isEmpty();
    }

    @Test
    void shouldNotAutocraftMissingResourcesWhenPatternIsMissing(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        sut.setAutocrafting(true);

        storage.addSource(new StorageImpl());

        exportState.setRequestedResource(0, A, 20);

        // Act
        sut.doWork();

        // Assert
        assertThat(exportState.getExportedResource(0)).isNull();
        assertThat(exportState.getExportedAmount(0)).isZero();
        assertThat(sut.getLastResult(0)).isEqualTo(InterfaceTransferResult.RESOURCE_MISSING);
        assertThat(storage.getAll()).isEmpty();
        assertThat(patternProvider.getTasks()).isEmpty();
    }

    @Test
    void shouldNotAutocraftMissingResourcesWhenIngredientsForPatternAreMissing(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        sut.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 1).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());

        exportState.setRequestedResource(0, A, 20);

        // Act
        sut.doWork();

        // Assert
        assertThat(exportState.getExportedResource(0)).isNull();
        assertThat(exportState.getExportedAmount(0)).isZero();
        assertThat(sut.getLastResult(0)).isEqualTo(InterfaceTransferResult.AUTOCRAFTING_MISSING_RESOURCES);
        assertThat(storage.getAll()).isEmpty();
        assertThat(patternProvider.getTasks()).isEmpty();
    }

    @Test
    void shouldAutocraftMissingResources(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        sut.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 1).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());
        storage.insert(C, 100, Action.EXECUTE, Actor.EMPTY);

        exportState.setRequestedResource(0, A, 20);

        // Act
        sut.doWork();

        // Assert
        assertThat(exportState.getExportedResource(0)).isNull();
        assertThat(exportState.getExportedAmount(0)).isZero();
        assertThat(sut.getLastResult(0)).isEqualTo(InterfaceTransferResult.AUTOCRAFTING_STARTED);
        assertThat(storage.getAll()).usingRecursiveFieldByFieldElementComparator().containsExactly(
            new ResourceAmount(C, 100)
        );
        assertThat(patternProvider.getTasks())
            .hasSize(1)
            .allMatch(t -> t.getAmount() == 10);
    }

    @Test
    void shouldAutocraftMissingResourcesWithLessIngredientsThanNecessary(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        sut.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 1).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());
        storage.insert(C, 5, Action.EXECUTE, Actor.EMPTY);

        exportState.setRequestedResource(0, A, 20);

        // Act
        sut.doWork();

        // Assert
        assertThat(exportState.getExportedResource(0)).isNull();
        assertThat(exportState.getExportedAmount(0)).isZero();
        assertThat(sut.getLastResult(0)).isEqualTo(InterfaceTransferResult.AUTOCRAFTING_STARTED);
        assertThat(storage.getAll()).usingRecursiveFieldByFieldElementComparator().containsExactly(
            new ResourceAmount(C, 5)
        );
        assertThat(patternProvider.getTasks())
            .hasSize(1)
            .allMatch(t -> t.getAmount() == 5);
    }

    @Test
    void shouldAutocraftMoreMissingResourcesWhenAlreadyHavingInitialResource(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        sut.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 1).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());
        storage.insert(C, 100, Action.EXECUTE, Actor.EMPTY);

        exportState.setRequestedResource(0, A, 30);
        exportState.setCurrentlyExported(0, A, 10);

        // Act
        sut.doWork();

        // Assert
        assertThat(exportState.getExportedResource(0)).isEqualTo(A);
        assertThat(exportState.getExportedAmount(0)).isEqualTo(10);
        assertThat(sut.getLastResult(0)).isEqualTo(InterfaceTransferResult.AUTOCRAFTING_STARTED);
        assertThat(storage.getAll()).usingRecursiveFieldByFieldElementComparator().containsExactly(
            new ResourceAmount(C, 100)
        );
        assertThat(patternProvider.getTasks())
            .hasSize(1)
            .allMatch(t -> t.getAmount() == 10);
    }

    @Test
    void shouldStartOwnTaskAndNotTakeOutputOfOtherTaskForSameResource(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage,
        @InjectNetworkAutocraftingComponent final AutocraftingNetworkComponent autocrafting
    ) {
        // Arrange
        sut.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 1).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());
        storage.insert(C, 100, Action.EXECUTE, Actor.EMPTY);

        exportState.setRequestedResource(0, A, 4);

        assertThat(autocrafting.startTask(A, 4, Actor.EMPTY, false, CancellationToken.NONE)).isPresent();

        // Act
        sut.doWork();
        assertThat(sut.getLastResult(0)).isEqualTo(InterfaceTransferResult.AUTOCRAFTING_STARTED);
        assertThat(patternProvider.getTasks()).hasSize(2);
        for (int i = 0; i < 20; ++i) {
            patternProvider.doWork();
            sut.doWork();
        }

        // Assert
        assertThat(patternProvider.getTasks()).isEmpty();
        assertThat(exportState.getExportedResource(0)).isEqualTo(A);
        assertThat(exportState.getExportedAmount(0)).isEqualTo(4);
        assertThat(storage.getAll()).usingRecursiveFieldByFieldElementComparator().containsExactlyInAnyOrder(
            new ResourceAmount(A, 4),
            new ResourceAmount(C, 92)
        );
    }

    @Test
    void shouldInsertOutputOfAutocraftingTaskDirectlyIntoExportSlot(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        sut.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 1).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());
        storage.insert(C, 100, Action.EXECUTE, Actor.EMPTY);

        exportState.setRequestedResource(0, A, 4);
        otherInterfaceExportState.setRequestedResource(0, A, 4);

        sut.doWork();

        // Act
        completeTasks();
        otherInterface.doWork();

        // Assert
        assertThat(patternProvider.getTasks()).isEmpty();
        assertThat(exportState.getExportedResource(0)).isEqualTo(A);
        assertThat(exportState.getExportedAmount(0)).isEqualTo(4);
        assertThat(sut.getLastResult(0)).isEqualTo(InterfaceTransferResult.EXPORTED);
        assertThat(otherInterfaceExportState.getExportedResource(0)).isNull();
        assertThat(storage.getAll()).usingRecursiveFieldByFieldElementComparator().containsExactly(
            new ResourceAmount(C, 96)
        );
    }

    @Test
    void shouldOnlyInsertOutputOfAutocraftingTaskThatIsStillNeededIntoPartiallyFilledExportSlot(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        sut.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 4).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());
        storage.insert(C, 100, Action.EXECUTE, Actor.EMPTY);

        exportState.setRequestedResource(0, A, 4);
        exportState.setExportSlot(0, A, 1);

        sut.doWork();

        // Act
        completeTasks();

        // Assert
        assertThat(patternProvider.getTasks()).isEmpty();
        assertThat(exportState.getExportedResource(0)).isEqualTo(A);
        assertThat(exportState.getExportedAmount(0)).isEqualTo(4);
        assertThat(storage.getAll()).usingRecursiveFieldByFieldElementComparator().containsExactlyInAnyOrder(
            new ResourceAmount(A, 1),
            new ResourceAmount(C, 99)
        );
    }

    @Test
    void shouldStartAutocraftingTaskPerInterfaceThatIsMissingTheSameResource(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        sut.setAutocrafting(true);
        otherInterface.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 1).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());
        storage.insert(C, 100, Action.EXECUTE, Actor.EMPTY);

        exportState.setRequestedResource(0, A, 4);
        otherInterfaceExportState.setRequestedResource(0, A, 3);

        // Act
        sut.doWork();
        otherInterface.doWork();
        completeTasks();

        // Assert
        assertThat(patternProvider.getTasks()).isEmpty();
        assertThat(exportState.getExportedAmount(0)).isEqualTo(4);
        assertThat(otherInterfaceExportState.getExportedAmount(0)).isEqualTo(3);
        assertThat(storage.getAll()).usingRecursiveFieldByFieldElementComparator().containsExactly(
            new ResourceAmount(C, 93)
        );
    }

    @Test
    void shouldNotStartAnotherAutocraftingTaskWhileOwnTaskIsRunning(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        sut.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 1).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());
        storage.insert(C, 100, Action.EXECUTE, Actor.EMPTY);

        exportState.setRequestedResource(0, A, 4);

        // Act
        sut.doWork();
        sut.doWork();

        // Assert
        assertThat(sut.getLastResult(0)).isEqualTo(InterfaceTransferResult.AUTOCRAFTING_STARTED);
        assertThat(patternProvider.getTasks())
            .hasSize(1)
            .allMatch(t -> t.getAmount() == 4);
        assertThat(sut.getAutocraftingTasks()).hasSize(1).containsValue(new InterfaceAutocraftingTask(0, A));
    }

    @Test
    void shouldStartAutocraftingTaskPerSlotThatIsMissingTheSameResource(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        sut.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 1).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());
        storage.insert(C, 100, Action.EXECUTE, Actor.EMPTY);

        exportState.setRequestedResource(0, A, 4);
        exportState.setRequestedResource(1, A, 3);

        // Act & assert
        sut.doWork();
        assertThat(sut.getLastResult(0)).isEqualTo(InterfaceTransferResult.AUTOCRAFTING_STARTED);
        assertThat(sut.getLastResult(1)).isEqualTo(InterfaceTransferResult.AUTOCRAFTING_STARTED);
        assertThat(patternProvider.getTasks())
            .extracting(Task::getAmount)
            .containsExactlyInAnyOrder(4L, 3L);
        assertThat(sut.getAutocraftingTasks().values()).containsExactlyInAnyOrder(
            new InterfaceAutocraftingTask(0, A),
            new InterfaceAutocraftingTask(1, A)
        );

        completeTasks();
        assertThat(patternProvider.getTasks()).isEmpty();
        assertThat(exportState.getExportedResource(0)).isEqualTo(A);
        assertThat(exportState.getExportedAmount(0)).isEqualTo(4);
        assertThat(exportState.getExportedResource(1)).isEqualTo(A);
        assertThat(exportState.getExportedAmount(1)).isEqualTo(3);
        assertThat(storage.getAll()).usingRecursiveFieldByFieldElementComparator().containsExactly(
            new ResourceAmount(C, 93)
        );
    }

    @Test
    void shouldInsertRestOfAutocraftingTaskOutputIntoNetwork(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        sut.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 4).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());
        storage.insert(C, 100, Action.EXECUTE, Actor.EMPTY);

        exportState.setRequestedResource(0, A, 2);
        sut.doWork();
        exportState.setRequestedResource(1, A, 1);

        // Act
        completeTasks();

        // Assert
        assertThat(patternProvider.getTasks()).isEmpty();
        assertThat(exportState.getExportedResource(0)).isEqualTo(A);
        assertThat(exportState.getExportedAmount(0)).isEqualTo(2);
        assertThat(exportState.getExportedResource(1)).isNull();
        assertThat(storage.getAll()).usingRecursiveFieldByFieldElementComparator().containsExactlyInAnyOrder(
            new ResourceAmount(A, 2),
            new ResourceAmount(C, 99)
        );
    }

    @Test
    void shouldInsertByproductsOfAutocraftingTaskIntoNetwork(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        sut.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 1).output(B, 1).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());
        storage.insert(C, 100, Action.EXECUTE, Actor.EMPTY);

        exportState.setRequestedResource(0, A, 4);
        sut.doWork();
        exportState.setRequestedResource(1, B, 4);

        // Act
        completeTasks();

        // Assert
        assertThat(patternProvider.getTasks()).isEmpty();
        assertThat(exportState.getExportedResource(0)).isEqualTo(A);
        assertThat(exportState.getExportedAmount(0)).isEqualTo(4);
        assertThat(exportState.getExportedResource(1)).isNull();
        assertThat(storage.getAll()).usingRecursiveFieldByFieldElementComparator().containsExactlyInAnyOrder(
            new ResourceAmount(B, 4),
            new ResourceAmount(C, 96)
        );
    }

    @Test
    void shouldInsertOutputOfAutocraftingTaskIntoNetworkWhenNoLongerRequested(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        sut.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 1).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());
        storage.insert(C, 100, Action.EXECUTE, Actor.EMPTY);

        exportState.setRequestedResource(0, A, 4);
        sut.doWork();

        // Act
        exportState.clearRequestedResources();
        completeTasks();

        // Assert
        assertThat(patternProvider.getTasks()).isEmpty();
        assertThat(exportState.getExportedResource(0)).isNull();
        assertThat(storage.getAll()).usingRecursiveFieldByFieldElementComparator().containsExactlyInAnyOrder(
            new ResourceAmount(A, 4),
            new ResourceAmount(C, 96)
        );
    }

    @Test
    void shouldNotTakeOutputOfAutocraftingTaskWhenInactive(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        sut.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 1).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());
        storage.insert(C, 100, Action.EXECUTE, Actor.EMPTY);

        exportState.setRequestedResource(0, A, 4);
        sut.doWork();

        // Act
        sut.setActive(false);
        completeTasks();

        // Assert
        assertThat(patternProvider.getTasks()).isEmpty();
        assertThat(exportState.getExportedResource(0)).isNull();
        assertThat(storage.getAll()).usingRecursiveFieldByFieldElementComparator().containsExactlyInAnyOrder(
            new ResourceAmount(A, 4),
            new ResourceAmount(C, 96)
        );
    }

    @Test
    void shouldNotTakeOutputOfAutocraftingTaskWhenAutocraftingIsDisabled(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        sut.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 1).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());
        storage.insert(C, 100, Action.EXECUTE, Actor.EMPTY);

        exportState.setRequestedResource(0, A, 4);
        sut.doWork();

        // Act
        sut.setAutocrafting(false);
        completeTasks();

        // Assert
        assertThat(patternProvider.getTasks()).isEmpty();
        assertThat(exportState.getExportedResource(0)).isNull();
        assertThat(storage.getAll()).usingRecursiveFieldByFieldElementComparator().containsExactlyInAnyOrder(
            new ResourceAmount(A, 4),
            new ResourceAmount(C, 96)
        );
    }

    @Test
    void shouldNotTakeOutputOfAutocraftingTaskAfterLeavingNetwork(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        sut.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 1).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());
        storage.insert(C, 100, Action.EXECUTE, Actor.EMPTY);

        exportState.setRequestedResource(0, A, 4);
        sut.doWork();

        // Act
        sut.setNetwork(null);
        completeTasks();

        // Assert
        assertThat(patternProvider.getTasks()).isEmpty();
        assertThat(exportState.getExportedResource(0)).isNull();
        assertThat(storage.getAll()).usingRecursiveFieldByFieldElementComparator().containsExactlyInAnyOrder(
            new ResourceAmount(A, 4),
            new ResourceAmount(C, 96)
        );
    }

    @Test
    void shouldTakeOutputOfRestoredAutocraftingTask(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        sut.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 1).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());
        storage.insert(C, 100, Action.EXECUTE, Actor.EMPTY);

        exportState.setRequestedResource(0, A, 4);
        sut.doWork();
        final Map<TaskId, InterfaceAutocraftingTask> tasks = Map.copyOf(sut.getAutocraftingTasks());

        // Act
        otherInterface.setAutocrafting(true);
        otherInterface.setExportState(exportState);
        otherInterface.setAutocraftingTasks(tasks);
        sut.setAutocraftingTasks(Map.of());
        completeTasks();

        // Assert
        assertThat(patternProvider.getTasks()).isEmpty();
        assertThat(otherInterface.getAutocraftingTasks()).isEqualTo(tasks);
        assertThat(exportState.getExportedResource(0)).isEqualTo(A);
        assertThat(exportState.getExportedAmount(0)).isEqualTo(4);
        assertThat(storage.getAll()).usingRecursiveFieldByFieldElementComparator().containsExactly(
            new ResourceAmount(C, 96)
        );
    }

    @Test
    void shouldStartNewAutocraftingTaskWhenOwnTaskIsFinished(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        sut.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 1).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());
        storage.insert(C, 100, Action.EXECUTE, Actor.EMPTY);

        exportState.setRequestedResource(0, A, 4);
        sut.doWork();
        final TaskId firstTaskId = sut.getAutocraftingTasks().keySet().iterator().next();
        completeTasks();
        assertThat(patternProvider.getTasks()).isEmpty();
        exportState.setRequestedResource(0, A, 8);

        // Act
        sut.doWork();

        // Assert
        assertThat(sut.getLastResult(0)).isEqualTo(InterfaceTransferResult.AUTOCRAFTING_STARTED);
        assertThat(patternProvider.getTasks()).hasSize(1);
        assertThat(sut.getAutocraftingTasks()).hasSize(1).doesNotContainKey(firstTaskId)
            .containsValue(new InterfaceAutocraftingTask(0, A));
    }

    @Test
    void shouldNotifyListenerWhenAutocraftingTasksChange(
        @InjectNetworkStorageComponent final StorageNetworkComponent storage
    ) {
        // Arrange
        final AtomicInteger changes = new AtomicInteger();
        sut.setAutocraftingTasksListener(changes::incrementAndGet);
        sut.setAutocrafting(true);
        patternProvider.tryUpdatePattern(1, pattern().output(A, 1).ingredient(C, 1).build());

        storage.addSource(new StorageImpl());
        storage.insert(C, 100, Action.EXECUTE, Actor.EMPTY);

        exportState.setRequestedResource(0, A, 4);

        // Act & assert
        sut.doWork();
        assertThat(changes).hasValue(1);

        sut.doWork();
        assertThat(changes).hasValue(1);

        completeTasks();
        exportState.setRequestedResource(0, A, 8);
        sut.doWork();
        assertThat(changes).hasValue(3);

        sut.setAutocraftingTasks(Map.of());
        assertThat(changes).hasValue(3);
    }

    private void completeTasks() {
        for (int i = 0; i < 10; ++i) {
            patternProvider.doWork();
        }
    }
}
