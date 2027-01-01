package com.refinedmods.refinedstorage.common.autocrafting;

import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.common.support.resource.ResourceCodecs;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;

public final class OwnedAutocraftingTasksCodec {
    public static final Codec<Map<TaskId, ResourceKey>> CODEC = create(ResourceCodecs.NATIVE_CODEC.fieldOf("resource"));

    private OwnedAutocraftingTasksCodec() {
    }

    public static <T> Codec<Map<TaskId, T>> create(final MapCodec<T> taskCodec) {
        final Codec<Map.Entry<TaskId, T>> entryCodec = RecordCodecBuilder.create(
            instance -> instance.group(
                UUIDUtil.CODEC.fieldOf("id").forGetter(entry -> entry.getKey().id()),
                taskCodec.forGetter(Map.Entry::getValue)
            ).apply(instance, (id, task) -> Map.entry(new TaskId(id), task))
        );
        return entryCodec.listOf().xmap(OwnedAutocraftingTasksCodec::toMap, tasks -> List.copyOf(tasks.entrySet()));
    }

    private static <T> Map<TaskId, T> toMap(final List<Map.Entry<TaskId, T>> tasks) {
        final Map<TaskId, T> tasksById = new LinkedHashMap<>();
        tasks.forEach(task -> tasksById.put(task.getKey(), task.getValue()));
        return tasksById;
    }
}
