package com.refinedmods.refinedstorage.common.support.direction;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public class BiDirectionType implements DirectionType<BiDirection> {
    public static final DirectionType<BiDirection> INSTANCE = new BiDirectionType();

    private static final EnumProperty<BiDirection> PROPERTY = EnumProperty.create("direction", BiDirection.class);

    private BiDirectionType() {
    }

    @Override
    public EnumProperty<BiDirection> getProperty() {
        return PROPERTY;
    }

    @Override
    public BiDirection getDefault() {
        return BiDirection.NORTH;
    }

    @Override
    public Direction extractDirection(final BiDirection direction) {
        return switch (direction) {
            case NORTH -> Direction.NORTH;
            case EAST -> Direction.EAST;
            case SOUTH -> Direction.SOUTH;
            case WEST -> Direction.WEST;
            case UP_NORTH, UP_EAST, UP_SOUTH, UP_WEST -> Direction.UP;
            case DOWN_NORTH, DOWN_EAST, DOWN_SOUTH, DOWN_WEST -> Direction.DOWN;
        };
    }

    @Override
    public BiDirection getDirection(final Direction clickedFace,
                                    final Direction playerFacing,
                                    final float playerPitch) {
        if (playerPitch > 65) {
            return BiDirection.forUp(playerFacing);
        } else if (playerPitch < -65) {
            return BiDirection.forDown(playerFacing.getOpposite());
        } else {
            return BiDirection.forHorizontal(playerFacing.getOpposite());
        }
    }

    @Override
    public BiDirection cycle(final BiDirection direction) {
        return direction.cycle();
    }

    @Override
    public BiDirection rotate(final BiDirection direction, final Rotation rotation) {
        return direction.rotate(rotation);
    }

    @Override
    public BiDirection mirror(final BiDirection direction, final Mirror mirror) {
        return direction.mirror(mirror);
    }
}
