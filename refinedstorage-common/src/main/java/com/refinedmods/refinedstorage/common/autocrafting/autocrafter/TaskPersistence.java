package com.refinedmods.refinedstorage.common.autocrafting.autocrafter;

import com.refinedmods.refinedstorage.api.autocrafting.task.Task;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskImpl;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskSnapshot;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.refinedmods.refinedstorage.common.autocrafting.autocrafter.TaskSnapshotPersistence.decodeSnapshot;
import static com.refinedmods.refinedstorage.common.autocrafting.autocrafter.TaskSnapshotPersistence.encodeSnapshot;

public final class TaskPersistence {
    private static final Logger LOGGER = LoggerFactory.getLogger(TaskPersistence.class);
    private static final String TAG_TASKS = "tasks";

    private TaskPersistence() {
    }

    public static void save(final CompoundTag tag, final List<Task> tasks) {
        final ListTag taskTags = new ListTag();
        for (final Task task : tasks) {
            if (task instanceof TaskImpl taskImpl) {
                try {
                    taskTags.add(encodeSnapshot(taskImpl.createSnapshot()));
                } catch (final Exception e) {
                    LOGGER.error("Error while saving task {} {}", task.getResource(), task.getAmount(), e);
                }
            }
        }
        tag.put(TAG_TASKS, taskTags);
    }

    public static void load(final CompoundTag tag, final Consumer<Task> taskConsumer) {
        if (!tag.contains(TAG_TASKS)) {
            return;
        }
        final ListTag taskTags = tag.getList(TAG_TASKS, Tag.TAG_COMPOUND);
        for (int i = 0; i < taskTags.size(); ++i) {
            try {
                final TaskSnapshot snapshot = decodeSnapshot(taskTags.getCompound(i));
                taskConsumer.accept(new TaskImpl(snapshot));
            } catch (final Exception e) {
                LOGGER.error("Error while loading task, skipping", e);
            }
        }
    }
}
