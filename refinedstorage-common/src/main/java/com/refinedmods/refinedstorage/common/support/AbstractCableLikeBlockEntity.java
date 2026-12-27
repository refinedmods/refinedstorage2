package com.refinedmods.refinedstorage.common.support;

import com.refinedmods.refinedstorage.api.network.impl.node.AbstractNetworkNode;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.networking.CableAttachment;
import com.refinedmods.refinedstorage.common.api.networking.CableAttachmentContext;
import com.refinedmods.refinedstorage.common.api.networking.CableAttachmentType;
import com.refinedmods.refinedstorage.common.api.support.network.InWorldNetworkNodeContainer;
import com.refinedmods.refinedstorage.common.api.support.network.NetworkNodeContainerProvider;
import com.refinedmods.refinedstorage.common.networking.CableConnections;
import com.refinedmods.refinedstorage.common.support.network.AbstractBaseNetworkNodeContainerBlockEntity;
import com.refinedmods.refinedstorage.common.util.PlatformUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.support.AbstractDirectionalBlock.tryExtractDirection;

public abstract class AbstractCableLikeBlockEntity<T extends AbstractNetworkNode>
    extends AbstractBaseNetworkNodeContainerBlockEntity<T> {
    static final String TAG_ATTACHMENTS = "attachments";

    private static final Codec<Map<CableAttachmentType<?>, Object>> ATTACHMENTS_CODEC = Codec.dispatchedMap(
        RefinedStorageApi.INSTANCE.getCableAttachmentTypeRegistry().codec(),
        CableAttachmentType::getCodec
    );

    protected CableConnections connections = CableConnections.NONE;
    private final List<CableAttachment<?>> attachments = RefinedStorageApi.INSTANCE.getCableAttachmentTypeRegistry()
        .getAll()
        .stream()
        .<CableAttachment<?>>map(type -> type.create(new AttachmentContext()))
        .toList();

    protected AbstractCableLikeBlockEntity(final BlockEntityType<?> type,
                                           final BlockPos pos,
                                           final BlockState state,
                                           final T networkNode) {
        super(type, pos, state, networkNode);
    }

    @Override
    protected InWorldNetworkNodeContainer createMainContainer(final T networkNode) {
        return RefinedStorageApi.INSTANCE.createNetworkNodeContainer(this, networkNode)
            .connectionStrategy(new CableLikeConnectionStrategy(
                this::getBlockState,
                getBlockPos(),
                this::isConnectionBlocked
            ))
            .build();
    }

    @Override
    public void setLevel(final Level level) {
        super.setLevel(level);
        attachments.forEach(attachment -> attachment.setLevel(level));
    }

    @Override
    public void saveAdditional(final ValueOutput output) {
        super.saveAdditional(output);
        connections.store(output);
        storeAttachments(output);
    }

    @Override
    public void loadAdditional(final ValueInput input) {
        super.loadAdditional(input);
        connections = CableConnections.load(input);
        loadAttachments(input);
        if (level != null && level.isClientSide()) {
            Platform.INSTANCE.requestModelDataUpdateOnClient(this, true);
        }
    }

    public final void updateConnections() {
        this.connections = computeConnections(level, getBlockState(), worldPosition);
        setChanged();
    }

    @Override
    @Nullable
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(final HolderLookup.Provider registries) {
        final CompoundTag tag = super.getUpdateTag(registries);
        connections.store(tag);
        final TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        storeAttachments(output);
        return tag.merge(output.buildResult());
    }

    private void storeAttachments(final ValueOutput output) {
        final Map<CableAttachmentType<?>, Object> data = new HashMap<>();
        for (final CableAttachment<?> attachment : attachments) {
            final Object attachmentData = attachment.getData();
            if (attachmentData != null) {
                data.put(attachment.getType(), attachmentData);
            }
        }
        if (!data.isEmpty()) {
            output.store(TAG_ATTACHMENTS, ATTACHMENTS_CODEC, data);
        }
    }

    @SuppressWarnings("unchecked")
    private void loadAttachments(final ValueInput input) {
        final Map<CableAttachmentType<?>, Object> data = input.read(TAG_ATTACHMENTS, ATTACHMENTS_CODEC)
            .orElse(Map.of());
        attachments.forEach(attachment ->
            ((CableAttachment<Object>) attachment).load(data.get(attachment.getType())));
    }

    public CableConnections getConnections() {
        return connections;
    }

    final NonNullList<ItemStack> getAttachmentDrops() {
        final NonNullList<ItemStack> drops = NonNullList.create();
        attachments.forEach(attachment -> drops.addAll(attachment.getDrops()));
        return drops;
    }

    public final List<CableAttachment<?>> getAttachments() {
        return attachments;
    }

    final boolean isConnectionBlocked(final Direction direction) {
        return attachments.stream().anyMatch(attachment -> attachment.isConnectionBlocked(direction));
    }

    private void attachmentChanged() {
        if (level == null || level.isClientSide()) {
            return;
        }
        updateConnections();
        containers.update(level);
        getBlockState().updateNeighbourShapes(level, worldPosition, Block.UPDATE_ALL);
        PlatformUtil.sendBlockUpdateToClient(level, worldPosition);
    }

    public final VoxelShape addAttachmentsToShape(final BlockState state, final VoxelShape shape) {
        VoxelShape result = shape;
        for (final CableAttachment<?> attachment : attachments) {
            result = attachment.addToShape(state, result);
        }
        return result;
    }

    public final void transform(final Mirror mirror, final Rotation rotation) {
        connections = connections.transform(mirror, rotation);
        attachments.forEach(attachment -> attachment.transform(mirror, rotation));
    }

    private CableConnections computeConnections(@Nullable final Level level,
                                                final BlockState state,
                                                final BlockPos pos) {
        if (level == null) {
            return CableConnections.NONE;
        }
        final Direction myDirection = tryExtractDirection(state);
        final boolean north = hasVisualConnection(state, level, pos, Direction.NORTH, myDirection);
        final boolean east = hasVisualConnection(state, level, pos, Direction.EAST, myDirection);
        final boolean south = hasVisualConnection(state, level, pos, Direction.SOUTH, myDirection);
        final boolean west = hasVisualConnection(state, level, pos, Direction.WEST, myDirection);
        final boolean up = hasVisualConnection(state, level, pos, Direction.UP, myDirection);
        final boolean down = hasVisualConnection(state, level, pos, Direction.DOWN, myDirection);
        return new CableConnections(north, east, south, west, up, down);
    }

    private boolean hasVisualConnection(
        final BlockState blockState,
        final Level level,
        final BlockPos pos,
        final Direction direction,
        @Nullable final Direction blacklistedDirection
    ) {
        if (direction == blacklistedDirection || isConnectionBlocked(direction)) {
            return false;
        }
        final BlockPos offsetPos = pos.relative(direction);
        final NetworkNodeContainerProvider neighbor = Platform.INSTANCE.getContainerProvider(
            level,
            offsetPos,
            direction.getOpposite()
        );
        if (neighbor == null) {
            return false;
        }
        return neighbor.getContainers()
            .stream()
            .anyMatch(container -> container.canAcceptIncomingConnection(direction.getOpposite(), blockState));
    }

    @Override
    public void setBlockState(final BlockState newBlockState) {
        super.setBlockState(newBlockState);
        if (level != null && !level.isClientSide()) {
            updateConnections();
            PlatformUtil.sendBlockUpdateToClient(level, getBlockPos());
        }
    }

    private class AttachmentContext implements CableAttachmentContext {
        @Override
        public BlockEntity getBlockEntity() {
            return AbstractCableLikeBlockEntity.this;
        }

        @Override
        public void markChanged() {
            attachmentChanged();
        }
    }
}
