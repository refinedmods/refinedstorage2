package com.refinedmods.refinedstorage.api.network.impl.node;

/**
 * @deprecated Only kept for compatibility with addons built against Refined Storage 3.2.1 or earlier, such as Cable
 *     Tiers. Not used by Refined Storage. Use {@link ConfigurableEnergyNetworkNode} instead.
 */
@Deprecated
public class SimpleNetworkNode extends AbstractNetworkNode {
    private long energyUsage;

    public SimpleNetworkNode(final long energyUsage) {
        this.energyUsage = energyUsage;
    }

    public void setEnergyUsage(final long energyUsage) {
        this.energyUsage = energyUsage;
    }

    @Override
    public long getEnergyUsage() {
        return energyUsage;
    }
}
