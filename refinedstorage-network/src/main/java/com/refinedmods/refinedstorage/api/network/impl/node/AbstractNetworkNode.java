package com.refinedmods.refinedstorage.api.network.impl.node;

import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.energy.EnergyNetworkComponent;
import com.refinedmods.refinedstorage.api.network.node.NetworkNode;

import org.apiguardian.api.API;
import org.jspecify.annotations.Nullable;

@API(status = API.Status.STABLE, since = "2.0.0-milestone.1.0")
public abstract class AbstractNetworkNode implements NetworkNode {
    @Nullable
    protected Network network;
    private boolean active;

    @Override
    @Nullable
    public Network getNetwork() {
        return network;
    }

    @Override
    public void setNetwork(@Nullable final Network network) {
        this.network = network;
    }

    public void setActive(final boolean active) {
        this.active = active;
        onActiveChanged(active);
    }

    public boolean isActive() {
        return active;
    }

    public void doWork() {
        extractIdleEnergy();
    }

    public void extractIdleEnergy() {
        if (network == null || !active) {
            return;
        }
        network.getComponent(EnergyNetworkComponent.class).extract(getEnergyUsage());
    }

    protected void onActiveChanged(final boolean newActive) {
    }

    public abstract long getEnergyUsage();
}
