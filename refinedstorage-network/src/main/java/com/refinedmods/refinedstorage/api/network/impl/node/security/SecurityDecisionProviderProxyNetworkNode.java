package com.refinedmods.refinedstorage.api.network.impl.node.security;

import com.refinedmods.refinedstorage.api.network.impl.node.ConfigurableEnergyNetworkNode;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeType;
import com.refinedmods.refinedstorage.api.network.security.Permission;
import com.refinedmods.refinedstorage.api.network.security.SecurityActor;
import com.refinedmods.refinedstorage.api.network.security.SecurityDecision;
import com.refinedmods.refinedstorage.api.network.security.SecurityDecisionProvider;

import org.jspecify.annotations.Nullable;

public class SecurityDecisionProviderProxyNetworkNode extends ConfigurableEnergyNetworkNode
    implements SecurityDecisionProvider {
    private static final NetworkNodeType ACTIVE_SECURITY_DECISION_PROVIDER_TYPE = new NetworkNodeType() {
    };

    @Nullable
    private SecurityDecisionProvider delegate;

    public SecurityDecisionProviderProxyNetworkNode(final NetworkNodeType type, final long energyUsage) {
        super(type, energyUsage);
    }

    public SecurityDecisionProviderProxyNetworkNode(final NetworkNodeType type,
                                                    final long energyUsage,
                                                    final SecurityDecisionProvider delegate) {
        this(type, energyUsage);
        this.delegate = delegate;
    }

    public void setDelegate(@Nullable final SecurityDecisionProvider delegate) {
        this.delegate = delegate;
    }

    @Override
    public SecurityDecision isAllowed(final Permission permission, final SecurityActor actor) {
        if (delegate == null) {
            return SecurityDecision.PASS;
        }
        return delegate.isAllowed(permission, actor);
    }

    @Override
    public SecurityDecision isAllowed(final Permission permission) {
        if (delegate == null) {
            return SecurityDecision.PASS;
        }
        return delegate.isAllowed(permission);
    }

    @Override
    public boolean isProviderActive() {
        return isActive();
    }

    public static SecurityDecisionProviderProxyNetworkNode activeSecurityDecisionProvider(
        final SecurityDecisionProvider provider
    ) {
        final SecurityDecisionProviderProxyNetworkNode node = new SecurityDecisionProviderProxyNetworkNode(
            ACTIVE_SECURITY_DECISION_PROVIDER_TYPE,
            0,
            provider
        );
        node.setActive(true);
        return node;
    }
}
