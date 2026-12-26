package com.refinedmods.refinedstorage.common.storage;

import com.refinedmods.refinedstorage.common.api.storage.AbstractStorageContainerBlockItem;
import com.refinedmods.refinedstorage.common.api.storage.AbstractStorageContainerItem;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;

public final class StorageContainerItemEntityLifetime {
    private StorageContainerItemEntityLifetime() {
    }

    public static void onEntityJoin(final Entity entity) {
        if (entity instanceof ItemEntity itemEntity && isStorageContainer(itemEntity.getItem().getItem())) {
            itemEntity.setUnlimitedLifetime();
        }
    }

    private static boolean isStorageContainer(final Item item) {
        return item instanceof AbstractStorageContainerItem || item instanceof AbstractStorageContainerBlockItem;
    }
}
