package com.refinedmods.refinedstorage.common.networking;

import dev.ryanhcode.sable.companion.SableCompanion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

record NetworkReceiverKey(GlobalPos pos) {

    int getDistance(final Level level, final BlockPos from) {
        return (int)  Math.sqrt(
            SableCompanion.INSTANCE.distanceSquaredWithSubLevels(
                level,
                from.getX(), from.getY(), from.getZ(),
                pos.pos().getX(), pos.pos().getY(), pos.pos().getZ()
            ));
    }

    MutableComponent getDimensionName() {
        return getDimensionName(pos.dimension());
    }

    static MutableComponent getDimensionName(final ResourceKey<Level> dimension) {
        if (dimension == Level.OVERWORLD) {
            return Component.literal("Overworld");
        } else if (dimension == Level.END) {
            return Component.literal("The End");
        } else if (dimension == Level.NETHER) {
            return Component.literal("The Nether");
        }
        return Component.translatable(
            "dimension.%s.%s".formatted(dimension.location().getNamespace(), dimension.location().getPath())
        );
    }
}
