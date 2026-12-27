package com.refinedmods.refinedstorage.common.support;

import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.support.tooltip.ConfigurationTooltipComponent;
import com.refinedmods.refinedstorage.common.support.tooltip.ConfigurationTooltipProvider;

import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public class NetworkNodeBlockItem extends BaseBlockItem {
    @Nullable
    private final ConfigurationTooltipProvider configurationTooltipProvider;

    public NetworkNodeBlockItem(final Identifier id, final Block block, final Component helpText) {
        this(id, block, helpText, null);
    }

    public NetworkNodeBlockItem(final Identifier id,
                                final Block block,
                                final Component helpText,
                                @Nullable final ConfigurationTooltipProvider configurationTooltipProvider) {
        super(id, block, helpText);
        this.configurationTooltipProvider = configurationTooltipProvider;
    }

    public NetworkNodeBlockItem(final Block block, final Properties properties, @Nullable final Component helpText) {
        super(block, properties, helpText);
        this.configurationTooltipProvider = null;
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(final ItemStack stack) {
        if (configurationTooltipProvider == null) {
            return super.getTooltipImage(stack);
        }
        return ConfigurationTooltipComponent.create(stack, configurationTooltipProvider, getHelpText())
            .or(() -> super.getTooltipImage(stack));
    }

    @Override
    protected boolean placeBlock(final BlockPlaceContext ctx, final BlockState state) {
        if (ctx.getPlayer() instanceof ServerPlayer serverPlayer && !(RefinedStorageApi.INSTANCE.canPlaceNetworkNode(
            serverPlayer,
            ctx.getLevel(),
            ctx.getClickedPos(),
            state
        ))) {
            return false;
        }
        return super.placeBlock(ctx, state);
    }
}
