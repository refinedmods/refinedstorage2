package com.refinedmods.refinedstorage.common.support.render;

import com.refinedmods.refinedstorage.api.storage.StorageState;
import com.refinedmods.refinedstorage.common.storage.Disk;
import com.refinedmods.refinedstorage.common.support.direction.BiDirection;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;

import static com.refinedmods.refinedstorage.common.support.Colors.diskLedFull;
import static com.refinedmods.refinedstorage.common.support.Colors.diskLedInactive;
import static com.refinedmods.refinedstorage.common.support.Colors.diskLedNearCapacity;
import static com.refinedmods.refinedstorage.common.support.Colors.diskLedNormal;

public abstract class AbstractDiskLedBlockEntityRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {
    protected void renderLed(final PoseStack poseStack,
                             final VertexConsumer vertexConsumer,
                             final int x,
                             final int y,
                             final int z,
                             final Disk disk,
                             final Direction excludeDirection) {
        if (disk.state() == StorageState.NONE) {
            return;
        }
        final int color = getColor(disk.state());
        CubeBuilder.putCube(
            poseStack,
            vertexConsumer,
            x / 16F,
            y / 16F,
            z / 16F,
            (x + 1) / 16F,
            (y + 1) / 16F,
            (z + 1) / 16F,
            color >> 16 & 0xFF,
            color >> 8 & 0xFF,
            color & 0xFF,
            255,
            excludeDirection
        );
    }

    private int getColor(final StorageState state) {
        return switch (state) {
            case NONE -> 0;
            case INACTIVE -> diskLedInactive;
            case NORMAL -> diskLedNormal;
            case NEAR_CAPACITY -> diskLedNearCapacity;
            case FULL -> diskLedFull;
        };
    }

    protected static void rotate(final PoseStack poseStack, final BiDirection direction) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(direction.getQuaternion());
        poseStack.translate(-0.5F, -0.5F, -0.5F);
    }

    protected static void postRotate(final PoseStack poseStack) {
        poseStack.popPose();
    }
}
