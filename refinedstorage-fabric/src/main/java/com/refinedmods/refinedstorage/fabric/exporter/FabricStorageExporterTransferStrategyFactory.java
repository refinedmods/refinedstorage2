package com.refinedmods.refinedstorage.fabric.exporter;

import com.refinedmods.refinedstorage.api.network.impl.node.exporter.ExporterTransferStrategyImpl;
import com.refinedmods.refinedstorage.api.network.node.exporter.ExporterTransferStrategy;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.common.api.exporter.ExporterTransferStrategyFactory;
import com.refinedmods.refinedstorage.common.api.upgrade.UpgradeState;
import com.refinedmods.refinedstorage.common.exporter.ExporterTransferQuotaProvider;
import com.refinedmods.refinedstorage.fabric.storage.FabricStorageInsertableStorage;

import java.util.function.Function;

import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

public class FabricStorageExporterTransferStrategyFactory<T> implements ExporterTransferStrategyFactory {
    private final Class<? extends ResourceKey> resourceType;
    private final BlockApiLookup<Storage<T>, @Nullable Direction> lookup;
    private final Function<ResourceKey, @Nullable T> toPlatformMapper;
    private final long singleAmount;

    public FabricStorageExporterTransferStrategyFactory(final Class<? extends ResourceKey> resourceType,
                                                        final BlockApiLookup<Storage<T>, @Nullable Direction> lookup,
                                                        final Function<ResourceKey, @Nullable T> toPlatformMapper,
                                                        final long singleAmount) {
        this.resourceType = resourceType;
        this.lookup = lookup;
        this.toPlatformMapper = toPlatformMapper;
        this.singleAmount = singleAmount;
    }

    @Override
    public Class<? extends ResourceKey> getResourceType() {
        return resourceType;
    }

    @Override
    public ExporterTransferStrategy create(final ServerLevel level,
                                           final BlockPos pos,
                                           final Direction direction,
                                           final UpgradeState upgradeState) {
        final FabricStorageInsertableStorage<T> destination = new FabricStorageInsertableStorage<>(
            lookup,
            toPlatformMapper,
            level,
            pos,
            direction
        );
        return new ExporterTransferStrategyImpl(
            destination,
            new ExporterTransferQuotaProvider(singleAmount, upgradeState, destination::getAmount, true),
            new ExporterTransferQuotaProvider(singleAmount, upgradeState, destination::getAmount, false)
        );
    }
}
