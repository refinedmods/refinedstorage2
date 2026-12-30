package com.refinedmods.refinedstorage.common.autocrafting;

import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.common.support.resource.ResourceCodecs;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;

public final class OwnedAutocraftingTasksCodec {
    private static final Codec<Map.Entry<TaskId, ResourceKey>> TASK_CODEC = RecordCodecBuilder.create(
        instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(task -> task.getKey().id()),
            ResourceCodecs.NATIVE_CODEC.fieldOf("resource").forGetter(Map.Entry::getValue)
        ).apply(instance, (id, resource) -> Map.entry(new TaskId(id), resource))
    );
    public static final Codec<Map<TaskId, ResourceKey>> CODEC = TASK_CODEC.listOf().xmap(
        OwnedAutocraftingTasksCodec::toMap,
        tasks -> List.copyOf(tasks.entrySet())
    );

    private OwnedAutocraftingTasksCodec() {
    }

    private static Map<TaskId, ResourceKey> toMap(final List<Map.Entry<TaskId, ResourceKey>> tasks) {
        final Map<TaskId, ResourceKey> tasksById = new LinkedHashMap<>();
        tasks.forEach(task -> tasksById.put(task.getKey(), task.getValue()));
        return tasksById;
    }
}
