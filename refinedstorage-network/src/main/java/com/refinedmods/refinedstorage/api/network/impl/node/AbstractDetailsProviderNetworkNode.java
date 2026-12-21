package com.refinedmods.refinedstorage.api.network.impl.node;

import com.refinedmods.refinedstorage.api.network.node.MergedBaseNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.MergedNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetailsProvider;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeListener;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeType;

public abstract class AbstractDetailsProviderNetworkNode extends AbstractNetworkNode
    implements NetworkNodeDetailsProvider {
    private final NetworkNodeType type;
    private final NetworkNodeEventManager eventManager = new NetworkNodeEventManager();

    protected AbstractDetailsProviderNetworkNode(final NetworkNodeType type) {
        this.type = type;
    }

    @Override
    protected void onActiveChanged(final boolean newActive) {
        super.onActiveChanged(newActive);
        notifyDetailsChanged();
    }

    protected void notifyDetailsChanged() {
        eventManager.notifyDetailsChanged(getEnergyUsage(), isActive());
    }

    protected void notifyListeners(final Object event) {
        if (eventManager.hasListeners()) {
            eventManager.notifyListeners(event);
        }
    }

    protected boolean hasListeners() {
        return eventManager.hasListeners();
    }

    @Override
    public NetworkNodeType getType() {
        return type;
    }

    @Override
    public NetworkNodeDetails createDetails() {
        return new NetworkNodeDetails(getEnergyUsage(), isActive());
    }

    @Override
    public void mergeDetails(final MergedNetworkNodeDetails details) {
        details.getOrCreate(MergedBaseNetworkNodeDetails.ELEMENT).merge(getEnergyUsage(), isActive());
    }

    @Override
    public void addListener(final NetworkNodeListener listener) {
        eventManager.addListener(listener);
    }

    @Override
    public void removeListener(final NetworkNodeListener listener) {
        eventManager.removeListener(listener);
    }
}
