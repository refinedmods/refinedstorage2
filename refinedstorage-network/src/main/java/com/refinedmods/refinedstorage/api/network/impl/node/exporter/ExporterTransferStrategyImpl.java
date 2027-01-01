package com.refinedmods.refinedstorage.api.network.impl.node.exporter;

import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.node.exporter.ExporterTransferStrategy;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.InsertableStorage;

import java.util.function.ToLongFunction;

public class ExporterTransferStrategyImpl implements ExporterTransferStrategy {
    private final InsertableStorage destination;
    private final ToLongFunction<ResourceKey> transferQuotaProvider;
    private final ToLongFunction<ResourceKey> autocraftingQuotaProvider;

    public ExporterTransferStrategyImpl(final InsertableStorage destination,
                                        final ToLongFunction<ResourceKey> transferQuotaProvider,
                                        final ToLongFunction<ResourceKey> autocraftingQuotaProvider) {
        this.destination = destination;
        this.transferQuotaProvider = transferQuotaProvider;
        this.autocraftingQuotaProvider = autocraftingQuotaProvider;
    }

    @Override
    public long insert(final ResourceKey resource, final long amount, final Action action, final Actor actor) {
        return destination.insert(resource, amount, action, actor);
    }

    @Override
    public long getTransferQuota(final ResourceKey resource) {
        return transferQuotaProvider.applyAsLong(resource);
    }

    @Override
    public long getAutocraftingAmount(final ResourceKey resource) {
        return autocraftingQuotaProvider.applyAsLong(resource);
    }
}
