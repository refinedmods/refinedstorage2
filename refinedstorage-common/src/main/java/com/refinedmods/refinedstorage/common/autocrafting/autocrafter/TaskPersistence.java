package com.refinedmods.refinedstorage.common.autocrafting.autocrafter;

import com.refinedmods.refinedstorage.api.autocrafting.task.Task;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskImpl;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TaskPersistence {
    private static final Logger LOGGER = LoggerFactory.getLogger(TaskPersistence.class);
    private static final String TAG_TASKS = "tasks";

    private TaskPersistence() {
    }

    public static void save(final ValueOutput output, final List<Task> tasks) {
        output.store(TAG_TASKS, TaskSnapshotCodecs.LIST_CODEC, createSnapshots(tasks));
    }

    public static void load(final ValueInput input, final Consumer<Task> taskConsumer) {
        input.read(TAG_TASKS, TaskSnapshotCodecs.LIST_CODEC)
            .ifPresent(snapshots -> snapshots.forEach(snapshot -> taskConsumer.accept(new TaskImpl(snapshot))));
    }

    private static List<TaskSnapshot> createSnapshots(final List<Task> tasks) {
        final List<TaskSnapshot> snapshots = new ArrayList<>();
        for (final Task task : tasks) {
            if (task instanceof TaskImpl taskImpl) {
                try {
                    snapshots.add(taskImpl.createSnapshot());
                } catch (final Exception e) {
                    LOGGER.error("Error while creating snapshot for task {} {}", task.getResource(), task.getAmount(),
                        e);
                }
            }
        }
        return snapshots;
    }
}
