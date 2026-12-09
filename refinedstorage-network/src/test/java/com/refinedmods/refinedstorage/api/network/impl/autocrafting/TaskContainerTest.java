package com.refinedmods.refinedstorage.api.network.impl.autocrafting;

import com.refinedmods.refinedstorage.api.autocrafting.Pattern;
import com.refinedmods.refinedstorage.api.autocrafting.status.TaskStatus;
import com.refinedmods.refinedstorage.api.autocrafting.task.ExternalPatternSinkProvider;
import com.refinedmods.refinedstorage.api.autocrafting.task.StepBehavior;
import com.refinedmods.refinedstorage.api.autocrafting.task.Task;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskListener;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskState;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.autocrafting.ParentContainer;
import com.refinedmods.refinedstorage.api.network.autocrafting.PatternProvider;
import com.refinedmods.refinedstorage.api.network.impl.NetworkImpl;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.resource.list.MutableResourceList;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.root.RootStorage;
import com.refinedmods.refinedstorage.network.test.fixtures.NetworkTestFixtures;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.refinedmods.refinedstorage.network.test.fixtures.ResourceFixtures.A;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class TaskContainerTest {
    private Network network;
    private StorageNetworkComponent storage;
    private TaskContainer sut;

    @BeforeEach
    void setUp() {
        network = new NetworkImpl(NetworkTestFixtures.NETWORK_COMPONENT_MAP_FACTORY);
        storage = network.getComponent(StorageNetworkComponent.class);
        sut = new TaskContainer(mock(PatternProvider.class));
    }

    @Test
    void shouldNotThrowWhenTaskIsAddedWhileStepping() {
        // Arrange
        final FakeTask newTask = new FakeTask(false);
        final FakeTask completingTask = new FakeTask(true);
        final FakeTask stayingTask = new FakeTask(false);
        sut.onAddedIntoContainer(new AddingParentContainer(sut, newTask, storage));
        sut.add(completingTask, List.of(storage));
        sut.add(stayingTask, List.of(storage));

        // Act
        sut.step(network, StepBehavior.DEFAULT, TaskListener.EMPTY);

        // Assert
        assertThat(sut.getAll()).containsExactly(stayingTask, newTask);
        assertThat(completingTask.getState()).isEqualTo(TaskState.COMPLETED);
        assertThat(completingTask.getStepCount()).isEqualTo(1);
        assertThat(stayingTask.getStepCount()).isEqualTo(1);
        assertThat(newTask.getStepCount()).isEqualTo(0);
    }

    private static final class AddingParentContainer implements ParentContainer {
        private final TaskContainer container;
        private final Task taskToAdd;
        private final StorageNetworkComponent storage;

        AddingParentContainer(final TaskContainer container, final Task taskToAdd,
                              final StorageNetworkComponent storage) {
            this.container = container;
            this.taskToAdd = taskToAdd;
            this.storage = storage;
        }

        @Override
        public void add(final PatternProvider provider, final Pattern pattern, final int priority) {
            // no op
        }

        @Override
        public void remove(final PatternProvider provider, final Pattern pattern) {
            // no op
        }

        @Override
        public void update(final Pattern pattern, final int priority) {
            // no op
        }

        @Override
        public void taskAdded(final PatternProvider provider, final Task task) {
            // no op
        }

        @Override
        public void taskRemoved(final Task task) {
            // no op
        }

        @Override
        public void taskCompleted(final Task task) {
            container.add(taskToAdd, List.of(storage));
        }

        @Override
        public void taskChanged(final Task task) {
            // no op
        }
    }

    private static final class FakeTask implements Task {
        private final TaskId id = TaskId.create();
        private final boolean completes;
        private TaskState state = TaskState.READY;
        private int stepCount;

        FakeTask(final boolean completes) {
            this.completes = completes;
        }

        @Override
        public Actor getActor() {
            return Actor.EMPTY;
        }

        @Override
        public boolean shouldNotify() {
            return false;
        }

        @Override
        public ResourceKey getResource() {
            return A;
        }

        @Override
        public long getAmount() {
            return 1;
        }

        @Override
        public TaskId getId() {
            return id;
        }

        @Override
        public TaskState getState() {
            return state;
        }

        @Override
        public boolean step(final RootStorage rootStorage,
                            final ExternalPatternSinkProvider sinkProvider,
                            final StepBehavior stepBehavior,
                            final TaskListener listener) {
            stepCount++;
            if (completes) {
                state = TaskState.COMPLETED;
            }
            return completes;
        }

        @Override
        public void cancel() {
            // no op
        }

        @Override
        public TaskStatus getStatus() {
            return new TaskStatus(new TaskStatus.TaskInfo(id, A, 1, 0), state, 0, List.of());
        }

        @Override
        public void changed(final MutableResourceList.OperationResult change) {
            // no op
        }

        int getStepCount() {
            return stepCount;
        }
    }
}
