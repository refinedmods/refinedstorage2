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

public final class ItemNesting {
    private ItemNesting() {
    }

    public static boolean isTooDeep(final ItemStack stack, final HolderLookup.Provider registries) {
        final DataComponentPatch components = stack.getComponentsPatch();
        if (components.isEmpty()) {
            return false;
        }
        return DataComponentPatch.CODEC
            .encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), components)
            .mapOrElse(ItemNesting::isTooDeep, error -> true);
    }

    private static boolean isTooDeep(final Tag tag) {
        final ByteBuf buf = Unpooled.buffer();
        try {
            FriendlyByteBuf.writeNbt(buf, tag);
            FriendlyByteBuf.readNbt(buf, new NbtAccounter(Long.MAX_VALUE, ResourceCodecs.MAX_UNTRUSTED_NBT_DEPTH));
            return false;
        } catch (final NbtAccounterException e) {
            return true;
        } finally {
            buf.release();
        }
    }
}
