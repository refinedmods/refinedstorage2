package com.refinedmods.refinedstorage.common;

import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApiProxy;
import com.refinedmods.refinedstorage.common.storage.ResourceStorageType;
import com.refinedmods.refinedstorage.common.support.resource.FluidResource;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
import com.refinedmods.refinedstorage.common.support.resource.ResourceCodecs;
import com.refinedmods.refinedstorage.common.support.resource.ResourceTypes;

import java.util.concurrent.atomic.AtomicBoolean;

import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;

class SetupRefinedStorageApi implements BeforeAllCallback {
    private static final AtomicBoolean LOADED = new AtomicBoolean();

    @Override
    public void beforeAll(final ExtensionContext context) {
        if (LOADED.getAndSet(true)) {
            return;
        }
        ((RefinedStorageApiProxy) RefinedStorageApi.INSTANCE).setDelegate(new RefinedStorageApiImpl());
        RefinedStorageApi.INSTANCE.getResourceTypeRegistry().register(createIdentifier("item"), ResourceTypes.ITEM);
        RefinedStorageApi.INSTANCE.getResourceTypeRegistry().register(createIdentifier("fluid"), ResourceTypes.FLUID);
        RefinedStorageApi.INSTANCE.getStorageTypeRegistry().register(
            createIdentifier("item"),
            new ResourceStorageType(
                Component.literal("Item"),
                ResourceCodecs.NATIVE_ITEM_CODEC,
                ItemResource.class::isInstance,
                1,
                64
            )
        );
        RefinedStorageApi.INSTANCE.getStorageTypeRegistry().register(
            createIdentifier("fluid"),
            new ResourceStorageType(
                Component.literal("Fluid"),
                ResourceCodecs.NATIVE_FLUID_CODEC,
                FluidResource.class::isInstance,
                1000,
                16000
            )
        );
    }
}
