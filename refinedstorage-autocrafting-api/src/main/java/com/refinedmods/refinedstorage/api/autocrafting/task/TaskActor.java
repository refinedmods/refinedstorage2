package com.refinedmods.refinedstorage.api.autocrafting.task;

import com.refinedmods.refinedstorage.api.storage.Actor;

import org.apiguardian.api.API;

@API(status = API.Status.STABLE, since = "3.7.0")
public record TaskActor(TaskId taskId) implements Actor {
    @Override
    public String getName() {
        return taskId.toString();
    }
}
