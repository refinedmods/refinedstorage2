package com.refinedmods.refinedstorage.common.support.direction;

import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public interface DirectionType<T extends Enum<T> & StringRepresentable> {
    EnumProperty<T> getProperty();

    T getDefault();

    Direction extractDirection(T direction);

    T getDirection(Direction clickedFace, Direction playerFacing, float playerPitch);

    T cycle(T direction);

    T rotate(T direction, Rotation rotation);

    T mirror(T direction, Mirror mirror);
}
