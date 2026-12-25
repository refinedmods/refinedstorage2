package com.refinedmods.refinedstorage.common.grid;

import com.refinedmods.refinedstorage.api.network.node.grid.GridOperations;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.root.RootStorage;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceTag;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceType;

import java.util.List;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

record TestFluidResource(String name) implements PlatformResourceKey {
    static final long BUCKET_AMOUNT = 1000;

    @Override
    public long getInterfaceExportLimit() {
        return 0;
    }

    @Override
    public long getProcessingPatternLimit() {
        return 0;
    }

    @Override
    public List<ResourceTag> getTags() {
        return List.of();
    }

    @Override
    public ResourceType getResourceType() {
        return Type.INSTANCE;
    }

    private static final class Type implements ResourceType {
        private static final Type INSTANCE = new Type();

        @Override
        public MapCodec<PlatformResourceKey> getMapCodec() {
            throw new UnsupportedOperationException();
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, PlatformResourceKey> getStreamCodec() {
            throw new UnsupportedOperationException();
        }

        @Override
        public MutableComponent getTitle() {
            throw new UnsupportedOperationException();
        }

        @Override
        public ResourceLocation getSprite() {
            throw new UnsupportedOperationException();
        }

        @Override
        public long normalizeAmount(final double amount) {
            return (long) (amount * BUCKET_AMOUNT);
        }

        @Override
        public double getDisplayAmount(final long amount) {
            return amount / (double) BUCKET_AMOUNT;
        }

        @Override
        public long getInterfaceExportLimit() {
            return 0;
        }

        @Override
        public GridOperations createGridOperations(final RootStorage rootStorage, final Actor actor) {
            throw new UnsupportedOperationException();
        }
    }
}
