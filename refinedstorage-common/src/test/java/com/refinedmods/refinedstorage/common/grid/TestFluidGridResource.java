package com.refinedmods.refinedstorage.common.grid;

import com.refinedmods.refinedstorage.api.network.node.grid.GridExtractMode;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.repository.ResourceRepository;
import com.refinedmods.refinedstorage.common.api.grid.GridScrollMode;
import com.refinedmods.refinedstorage.common.api.grid.strategy.GridExtractionStrategy;
import com.refinedmods.refinedstorage.common.api.grid.strategy.GridScrollingStrategy;
import com.refinedmods.refinedstorage.common.api.grid.view.AbstractGridResource;
import com.refinedmods.refinedstorage.common.api.grid.view.GridResource;
import com.refinedmods.refinedstorage.common.api.grid.view.GridResourceType;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

class TestFluidGridResource extends AbstractGridResource<TestFluidResource> {
    TestFluidGridResource(final TestFluidResource resource) {
        super(resource, resource.name(), _ -> Set.of());
    }

    @Override
    public boolean canExtract(final ItemStack carriedStack, final ResourceRepository<GridResource> repository) {
        return false;
    }

    @Override
    public void onExtract(final GridExtractMode extractMode,
                          final boolean cursor,
                          final GridExtractionStrategy extractionStrategy) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void onScroll(final GridScrollMode scrollMode, final GridScrollingStrategy scrollingStrategy) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void render(final GuiGraphicsExtractor graphics, final int x, final int y) {
        throw new UnsupportedOperationException();
    }

    @Override
    public String getDisplayedAmount(final ResourceRepository<GridResource> repository) {
        return "";
    }

    @Override
    public String getAmountInTooltip(final ResourceRepository<GridResource> repository) {
        return "";
    }

    @Override
    public boolean is(final GridResource other) {
        return other instanceof TestFluidGridResource otherFluid && resource.equals(otherFluid.resource);
    }

    @Override
    public List<Component> getTooltip() {
        return List.of();
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage() {
        return Optional.empty();
    }

    @Override
    public int getRegistryId() {
        return 0;
    }

    @Override
    public List<ClientTooltipComponent> getExtractionHints(final ItemStack carriedStack,
                                                           final ResourceRepository<GridResource> repository) {
        return List.of();
    }

    @Override
    public GridResourceType getType() {
        throw new UnsupportedOperationException();
    }

    @Override
    @Nullable
    public ResourceAmount createAutocraftingRequest() {
        return null;
    }
}
