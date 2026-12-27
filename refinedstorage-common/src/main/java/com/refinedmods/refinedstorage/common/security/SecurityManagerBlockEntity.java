package com.refinedmods.refinedstorage.common.security;

import com.refinedmods.refinedstorage.api.network.impl.node.security.SecurityDecisionProviderProxyNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.security.SecurityDecisionProviderImpl;
import com.refinedmods.refinedstorage.api.network.node.MergedNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsBuilder;
import com.refinedmods.refinedstorage.common.api.networking.PlatformMergedNetworkNodeDetailsElement;
import com.refinedmods.refinedstorage.common.api.networking.PlatformNetworkNodeDetailsProvider;
import com.refinedmods.refinedstorage.common.api.security.SecurityHelper;
import com.refinedmods.refinedstorage.common.api.security.SecurityPolicyContainerItem;
import com.refinedmods.refinedstorage.common.api.support.network.InWorldNetworkNodeContainer;
import com.refinedmods.refinedstorage.common.api.support.network.NetworkNodeContainerProvider;
import com.refinedmods.refinedstorage.common.content.BlockEntities;
import com.refinedmods.refinedstorage.common.content.ContentNames;
import com.refinedmods.refinedstorage.common.content.DataComponents;
import com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsBuilderImpl;
import com.refinedmods.refinedstorage.common.support.FilteredContainer;
import com.refinedmods.refinedstorage.common.support.containermenu.NetworkNodeMenuProvider;
import com.refinedmods.refinedstorage.common.support.network.AbstractBaseNetworkNodeContainerBlockEntity;
import com.refinedmods.refinedstorage.common.support.network.NetworkNodeContainerProviderImpl;
import com.refinedmods.refinedstorage.common.support.network.PlatformNetworkNodeTypes;
import com.refinedmods.refinedstorage.common.support.tooltip.ConfigurationTooltipBuilder;

import java.util.Collection;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsBuilderImpl.createDetailsTranslation;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;

public class SecurityManagerBlockEntity
    extends AbstractBaseNetworkNodeContainerBlockEntity<SecurityDecisionProviderProxyNetworkNode>
    implements Clearable, NetworkNodeMenuProvider, PlatformNetworkNodeDetailsProvider {
    static final int CARD_AMOUNT = 18;

    private static final PlatformMergedNetworkNodeDetailsElement<SortedSet<String>> MERGED_PLAYER_NAMES =
        new PlatformMergedNetworkNodeDetailsElement<>() {
            @Override
            public SortedSet<String> create() {
                return new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            }

            @Override
            public void build(final SortedSet<String> playerNames,
                              final MergedNetworkNodeDetails merged,
                              final NetworkNodeDetailsBuilder builder) {
                addPlayerNames(playerNames, builder);
            }
        };

    private static final String TAG_SECURITY_CARDS = "sc";
    private static final String TAG_FALLBACK_SECURITY_CARD = "fsc";

    private final FilteredContainer securityCards = new FilteredContainer(
        CARD_AMOUNT,
        SecurityManagerBlockEntity::isValidSecurityCard
    ) {
        @Override
        public void setChanged() {
            super.setChanged();
            SecurityManagerBlockEntity.this.setChanged();
            invalidate();
        }
    };
    private final FilteredContainer fallbackSecurityCard = new FilteredContainer(
        1,
        SecurityManagerBlockEntity::isValidFallbackSecurityCard
    ) {
        @Override
        public void setChanged() {
            super.setChanged();
            SecurityManagerBlockEntity.this.setChanged();
            invalidate();
        }
    };

    private final SecurityDecisionProviderImpl securityDecisionProvider = new SecurityDecisionProviderImpl();

    public SecurityManagerBlockEntity(final BlockPos pos, final BlockState state) {
        super(
            BlockEntities.INSTANCE.getSecurityManager(),
            pos,
            state,
            new SecurityDecisionProviderProxyNetworkNode(
                PlatformNetworkNodeTypes.SECURITY_MANAGER,
                Platform.INSTANCE.getConfig().getSecurityManager().getEnergyUsage()
            )
        );
        mainNetworkNode.setDelegate(securityDecisionProvider);
    }

    @Override
    protected NetworkNodeContainerProvider createContainerProvider() {
        return new NetworkNodeContainerProviderImpl() {
            @Override
            public boolean canBuild(final ServerPlayer player) {
                return super.canBuild(player) || isPlacedBy(player.getGameProfile().id());
            }
        };
    }

    @Override
    protected InWorldNetworkNodeContainer createMainContainer(
        final SecurityDecisionProviderProxyNetworkNode networkNode) {
        return RefinedStorageApi.INSTANCE.createNetworkNodeContainer(this, networkNode)
            .connectionStrategy(new SecurityManagerConnectionStrategy(this::getBlockState, getBlockPos()))
            .build();
    }

    @Override
    protected void initialize(final ServerLevel level, final Direction direction) {
        super.initialize(level, direction);
        invalidate();
    }

    private void invalidate() {
        securityDecisionProvider.clearPolicies();
        long energyUsage = Platform.INSTANCE.getConfig().getSecurityManager().getEnergyUsage();
        for (int i = 0; i < securityCards.getContainerSize(); ++i) {
            final ItemStack securityCard = securityCards.getItem(i);
            if (!(securityCard.getItem() instanceof SecurityPolicyContainerItem securityPolicyContainerItem)) {
                continue;
            }
            energyUsage += securityPolicyContainerItem.getEnergyUsage();
            securityPolicyContainerItem.getPolicy(securityCard).ifPresent(
                policy -> securityPolicyContainerItem.getActor(securityCard).ifPresent(
                    actor -> securityDecisionProvider.setPolicy(actor, policy)));
        }
        energyUsage += updateDefaultPolicyAndGetEnergyUsage();
        mainNetworkNode.setEnergyUsage(energyUsage);
    }

    private long updateDefaultPolicyAndGetEnergyUsage() {
        final ItemStack fallbackSecurityCardStack = fallbackSecurityCard.getItem(0);
        if (fallbackSecurityCardStack.getItem() instanceof SecurityPolicyContainerItem securityPolicyContainerItem) {
            securityPolicyContainerItem.getPolicy(fallbackSecurityCardStack).ifPresentOrElse(
                securityDecisionProvider::setDefaultPolicy,
                () -> securityDecisionProvider.setDefaultPolicy(null)
            );
            return securityPolicyContainerItem.getEnergyUsage();
        }
        securityDecisionProvider.setDefaultPolicy(null);
        return 0;
    }

    @Override
    public void loadAdditional(final ValueInput input) {
        input.read(TAG_SECURITY_CARDS, ItemContainerContents.CODEC)
            .ifPresent(contents -> contents.copyInto(securityCards.getItems()));
        input.read(TAG_FALLBACK_SECURITY_CARD, ItemContainerContents.CODEC)
            .ifPresent(contents -> contents.copyInto(fallbackSecurityCard.getItems()));
        final boolean wasPlacedDismantled = level != null && !level.isClientSide();
        if (wasPlacedDismantled) {
            invalidate();
        }
        super.loadAdditional(input);
    }

    @Override
    public void saveAdditional(final ValueOutput output) {
        super.saveAdditional(output);
        output.store(TAG_SECURITY_CARDS, ItemContainerContents.CODEC,
            ItemContainerContents.fromItems(securityCards.getItems()));
        output.store(TAG_FALLBACK_SECURITY_CARD, ItemContainerContents.CODEC,
            ItemContainerContents.fromItems(fallbackSecurityCard.getItems()));
    }

    @Override
    public void preRemoveSideEffects(final BlockPos pos, final BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null) {
            final NonNullList<ItemStack> drops = NonNullList.create();
            for (int i = 0; i < securityCards.getContainerSize(); ++i) {
                drops.add(securityCards.getItem(i));
            }
            drops.add(fallbackSecurityCard.getItem(0));
            Containers.dropContents(level, pos, drops);
        }
    }

    @Override
    public final void clearContent() {
        securityCards.clearContent();
        fallbackSecurityCard.clearContent();
    }

    @Override
    public NetworkNodeDetails wrap(final NetworkNodeDetails details) {
        final NetworkNodeDetailsBuilderImpl builder = new NetworkNodeDetailsBuilderImpl();
        addPlayerNames(getPlayerNames(), builder);
        return builder.build(details);
    }

    @Override
    public void mergeDetails(final MergedNetworkNodeDetails details) {
        details.getOrCreate(MERGED_PLAYER_NAMES).addAll(getPlayerNames());
    }

    private SortedSet<String> getPlayerNames() {
        return getPlayerNames(securityCards.getItems());
    }

    private static SortedSet<String> getPlayerNames(final List<ItemStack> securityCards) {
        final SortedSet<String> playerNames = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (final ItemStack securityCard : securityCards) {
            final SecurityCardBoundPlayer boundPlayer = securityCard
                .get(DataComponents.INSTANCE.getSecurityCardBoundPlayer());
            if (boundPlayer != null) {
                playerNames.add(boundPlayer.playerName());
            }
        }
        return playerNames;
    }

    static void addConfigurationToTooltip(final ValueInput input, final ConfigurationTooltipBuilder builder) {
        addRedstoneModeToTooltip(input, builder);
        input.read(TAG_SECURITY_CARDS, ItemContainerContents.CODEC)
            .map(securityCards -> getPlayerNames(securityCards.allItemsCopyStream().toList()))
            .filter(playerNames -> !playerNames.isEmpty())
            .ifPresent(playerNames -> builder.text(createTranslation(
                "misc",
                "configuration.security_manager.players",
                String.join(", ", playerNames)
            )));
        final boolean hasFallbackSecurityCard = input.read(TAG_FALLBACK_SECURITY_CARD, ItemContainerContents.CODEC)
            .map(contents -> contents.nonEmptyItemCopyStream().findAny().isPresent())
            .orElse(false);
        if (hasFallbackSecurityCard) {
            builder.text(createTranslation("misc", "configuration.security_manager.fallback_security_card"));
        }
    }

    private static void addPlayerNames(final Collection<String> playerNames, final NetworkNodeDetailsBuilder builder) {
        if (playerNames.isEmpty()) {
            builder.text(createDetailsTranslation("security_manager.no_players"));
            return;
        }
        builder.text(createDetailsTranslation("security_manager.players", playerNames.size()));
        playerNames.forEach(playerName -> builder.text(Component.literal(playerName)));
    }

    FilteredContainer getSecurityCards() {
        return securityCards;
    }

    FilteredContainer getFallbackSecurityCard() {
        return fallbackSecurityCard;
    }

    static boolean isValidSecurityCard(final ItemStack stack) {
        return stack.getItem() instanceof SecurityPolicyContainerItem securityPolicyContainerItem
            && securityPolicyContainerItem.isValid(stack)
            && !(stack.getItem() instanceof FallbackSecurityCardItem);
    }

    static boolean isValidFallbackSecurityCard(final ItemStack stack) {
        return stack.getItem() instanceof FallbackSecurityCardItem;
    }

    @Override
    public Component getName() {
        return overrideName(ContentNames.SECURITY_MANAGER);
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(final int syncId, final Inventory inventory, final Player player) {
        return new SecurityManagerContainerMenu(syncId, inventory, this);
    }

    @Override
    public boolean canOpen(final ServerPlayer player) {
        final boolean isAllowedViaSecuritySystem = NetworkNodeMenuProvider.super.canOpen(player)
            && SecurityHelper.isAllowed(player, BuiltinPermission.SECURITY, containers.getContainers());
        return isAllowedViaSecuritySystem || isPlacedBy(player.getGameProfile().id());
    }
}
