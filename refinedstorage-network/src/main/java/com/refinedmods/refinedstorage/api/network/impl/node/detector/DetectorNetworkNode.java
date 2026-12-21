package com.refinedmods.refinedstorage.api.network.impl.node.detector;

import com.refinedmods.refinedstorage.api.network.impl.node.ConfigurableEnergyNetworkNode;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeType;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;

import org.jspecify.annotations.Nullable;

public class DetectorNetworkNode extends ConfigurableEnergyNetworkNode {
    private long amount;
    private DetectorMode mode = DetectorMode.EQUAL;
    @Nullable
    private ResourceKey configuredResource;
    @Nullable
    private DetectorAmountStrategy amountStrategy;

    public DetectorNetworkNode(final NetworkNodeType type, final long energyUsage) {
        super(type, energyUsage);
    }

    public void setConfiguredResource(@Nullable final ResourceKey configuredResource) {
        this.configuredResource = configuredResource;
    }

    public DetectorMode getMode() {
        return mode;
    }

    public void setMode(final DetectorMode mode) {
        this.mode = mode;
    }

    public long getAmount() {
        return amount;
    }

    public void setAmount(final long amount) {
        this.amount = amount;
    }

    public void setAmountStrategy(@Nullable final DetectorAmountStrategy amountStrategy) {
        this.amountStrategy = amountStrategy;
    }

    public void onActivatedChanged(final boolean activated) {
        notifyListeners(new DetectorActivatedChangedEvent(activated));
    }

    public boolean isActivated() {
        if (configuredResource == null || network == null || !isActive() || amountStrategy == null) {
            return false;
        }
        final long amountInNetwork = amountStrategy.getAmount(network, configuredResource);
        return switch (mode) {
            case UNDER -> amountInNetwork < amount;
            case EQUAL -> amountInNetwork == amount;
            case ABOVE -> amountInNetwork > amount;
        };
    }
}
