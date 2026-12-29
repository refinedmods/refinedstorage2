package com.refinedmods.refinedstorage.common.support.resource;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtAccounterException;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;

public final class ItemDataLimits {
    private ItemDataLimits() {
    }

    public static boolean isExceeded(final ItemStack stack, final HolderLookup.Provider registries) {
        final DataComponentPatch components = stack.getComponentsPatch();
        if (components.isEmpty()) {
            return false;
        }
        return DataComponentPatch.CODEC
            .encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), components)
            .mapOrElse(ItemDataLimits::isExceeded, error -> true);
    }

    private static boolean isExceeded(final Tag tag) {
        return isExceeded(tag, ResourceCodecs.MAX_UNTRUSTED_NBT_BYTES, ResourceCodecs.MAX_UNTRUSTED_NBT_DEPTH);
    }

    public static boolean isExceeded(final Tag tag, final long maxBytes, final int maxDepth) {
        final ByteBuf buf = Unpooled.buffer();
        try {
            FriendlyByteBuf.writeNbt(buf, tag);
            FriendlyByteBuf.readNbt(buf, new NbtAccounter(maxBytes, maxDepth));
            return false;
        } catch (final NbtAccounterException e) {
            return true;
        } finally {
            buf.release();
        }
    }
}
