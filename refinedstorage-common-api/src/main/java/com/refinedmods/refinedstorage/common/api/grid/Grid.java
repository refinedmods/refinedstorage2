package com.refinedmods.refinedstorage.common.api.grid;

import com.refinedmods.refinedstorage.api.autocrafting.preview.PreviewProvider;
import com.refinedmods.refinedstorage.api.autocrafting.status.TaskStatus;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.network.node.grid.GridOperations;
import com.refinedmods.refinedstorage.api.network.node.grid.GridWatcher;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.Storage;
import com.refinedmods.refinedstorage.api.storage.TrackedResourceAmount;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceType;

import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.apiguardian.api.API;

@API(status = API.Status.STABLE, since = "2.0.0-milestone.3.0")
public interface Grid extends PreviewProvider {
    void addWatcher(GridWatcher watcher, Class<? extends Actor> actorType);

    void removeWatcher(GridWatcher watcher);

    Storage getItemStorage();

    boolean isGridActive();

    /**
     * Returns whether the grid can be used, and if not, why. Shown to the player when the grid can't be used.
     * Implementations that override this should make {@link #isGridActive()} return {@code true} only when this
     * returns {@link GridStatus#ACTIVE}.
     *
     * @return the status, {@link GridStatus#ACTIVE} or {@link GridStatus#INACTIVE} by default
     */
    @API(status = API.Status.STABLE, since = "3.6.0")
    default GridStatus getStatus() {
        return isGridActive() ? GridStatus.ACTIVE : GridStatus.INACTIVE;
    }

    List<TrackedResourceAmount> getResources(Class<? extends Actor> actorType);

    Set<PlatformResourceKey> getAutocraftableResources();

    Map<PlatformResourceKey, Set<TaskId>> getCurrentlyAutocrafting();

    List<TaskStatus> getAutocraftingTaskStatuses(Set<TaskId> taskIds);

    GridOperations createOperations(ResourceType resourceType, ServerPlayer player);

    boolean canMenuStayOpen(Player player);
}
