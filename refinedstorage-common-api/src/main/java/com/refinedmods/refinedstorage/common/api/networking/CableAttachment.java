package com.refinedmods.refinedstorage.common.api.networking;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.apiguardian.api.API;
import org.jspecify.annotations.Nullable;

/**
 * Something that an addon attaches to Cables, and to devices that connect like a Cable, such as the Importer.
 * Every block entity has its own attachment, created by the {@link CableAttachmentType}.
 *
 * @param <T> the type of the data that is stored
 */
@API(status = API.Status.STABLE, since = "3.6.0")
public interface CableAttachment<T> {
    CableAttachmentType<T> getType();

    /**
     * The data that is saved, and sent to the client.
     *
     * @return the data, or null if there is nothing to store
     */
    @Nullable
    T getData();

    /**
     * Called when the block entity is loaded, before or after it was added to a level.
     *
     * @param data the data, or null to reset the attachment, because nothing was stored
     */
    void load(@Nullable T data);

    /**
     * Called when the block entity is added to a level.
     *
     * @param level the level
     */
    void setLevel(Level level);

    /**
     * Call {@link CableAttachmentContext#markChanged()} after the return value changes.
     *
     * @param direction the direction
     * @return whether nothing can connect in this direction, and devices can't be rotated towards it
     */
    boolean isConnectionBlocked(Direction direction);

    /**
     * Called every time the shape is needed, so cache the result.
     *
     * @param state the state of the block
     * @param shape the shape of the block
     * @return the shape with the attachment
     */
    VoxelShape addToShape(BlockState state, VoxelShape shape);

    /**
     * What the block looks like to its neighbors, for connected textures.
     * Can be called on the threads that build the chunk meshes.
     *
     * @param state    the state of the block
     * @param side     the side that is looked at
     * @param queryPos the position of the block that is looking, if known
     * @return the state that the block looks like
     */
    BlockState getAppearance(BlockState state, Direction side, @Nullable BlockPos queryPos);

    /**
     * Called after loading, if the block is placed as part of a mirrored or rotated structure.
     * Can be called on the threads that generate the world.
     *
     * @param mirror   the mirror, which is applied first
     * @param rotation the rotation
     */
    void transform(Mirror mirror, Rotation rotation);

    /**
     * Called before a wrench rotates or dismantles the block.
     *
     * @param player    the player
     * @param hitResult where the block is hit
     * @return whether the wrench is used on the attachment, and not on the block
     */
    boolean useWrench(ServerPlayer player, BlockHitResult hitResult);

    /**
     * The items that are added to the loot of the block, and that drop when the block is dismantled with a wrench.
     * The item of the dismantled block doesn't keep what the attachment stored.
     *
     * @return the items
     */
    List<ItemStack> getDrops();
}
