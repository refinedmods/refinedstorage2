package com.refinedmods.refinedstorage.common.exporter;

import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.node.exporter.ExporterTransferStrategy;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.common.support.resource.FluidResource;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;

import java.util.Map;

import org.jspecify.annotations.Nullable;

import static java.util.Objects.requireNonNull;

class CompositeExporterTransferStrategy implements ExporterTransferStrategy {
    private final Map<Class<? extends ResourceKey>, ExporterTransferStrategy> strategies;
    private final ExporterTransferStrategy fastItemStrategy;
    private final ExporterTransferStrategy fastFluidStrategy;

    CompositeExporterTransferStrategy(final Map<Class<? extends ResourceKey>, ExporterTransferStrategy> strategies) {
        this.strategies = strategies;
        this.fastItemStrategy = requireNonNull(strategies.get(ItemResource.class));
        this.fastFluidStrategy = requireNonNull(strategies.get(FluidResource.class));
    }

    @Override
    public long insert(final ResourceKey resource, final long amount, final Action action, final Actor actor) {
        final ExporterTransferStrategy strategy = getStrategy(resource);
        return strategy == null ? 0 : strategy.insert(resource, amount, action, actor);
    }

    @Override
    public long getTransferQuota(final ResourceKey resource) {
        final ExporterTransferStrategy strategy = getStrategy(resource);
        return strategy == null ? 0 : strategy.getTransferQuota(resource);
    }

    @Override
    public long getAutocraftingAmount(final ResourceKey resource) {
        final ExporterTransferStrategy strategy = getStrategy(resource);
        return strategy == null ? 0 : strategy.getAutocraftingAmount(resource);
    }

    @Nullable
    private ExporterTransferStrategy getStrategy(final ResourceKey resource) {
        final Class<? extends ResourceKey> resourceClass = resource.getClass();
        if (resourceClass == ItemResource.class) {
            return fastItemStrategy;
        }
        if (resourceClass == FluidResource.class) {
            return fastFluidStrategy;
        }
        return strategies.get(resourceClass);
    }
}
