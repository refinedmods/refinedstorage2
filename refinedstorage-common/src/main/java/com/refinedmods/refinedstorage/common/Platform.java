package com.refinedmods.refinedstorage.common;

import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.energy.EnergyStorage;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.common.api.autocrafting.PatternProviderExternalPatternSinkFactory;
import com.refinedmods.refinedstorage.common.api.grid.strategy.GridInsertionStrategyFactory;
import com.refinedmods.refinedstorage.common.api.grid.view.GridResourceType;
import com.refinedmods.refinedstorage.common.api.support.energy.EnergyItemContext;
import com.refinedmods.refinedstorage.common.api.support.network.NetworkNodeContainerProvider;
import com.refinedmods.refinedstorage.common.api.support.resource.FluidOperationResult;
import com.refinedmods.refinedstorage.common.support.RecipeProvider;
import com.refinedmods.refinedstorage.common.support.containermenu.MenuOpener;
import com.refinedmods.refinedstorage.common.support.containermenu.TransferManager;
import com.refinedmods.refinedstorage.common.support.render.FluidRenderer;
import com.refinedmods.refinedstorage.common.support.resource.FluidResource;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

public interface Platform {
    Platform INSTANCE = new PlatformProxy();

    MenuOpener getMenuOpener();

    long getBucketAmount();

    Config getConfig();

    boolean canEditBoxLoseFocus(EditBox editBox);

    boolean isKeyDown(KeyMapping keyMapping);

    GridInsertionStrategyFactory getDefaultGridInsertionStrategyFactory();

    FluidRenderer getFluidRenderer();

    Optional<FluidOperationResult> drainContainer(ItemStack container);

    Optional<FluidOperationResult> fillContainer(ItemStack container, ResourceAmount resourceAmount);

    TransferManager createTransferManager(AbstractContainerMenu containerMenu);

    long insertIntoContainer(Container container, ItemResource itemResource, long amount, Action action);

    ItemStack getCloneItemStack(BlockState state, Level level, BlockHitResult hitResult, Player player);

    NonNullList<ItemStack> getRemainingCraftingItems(Player player,
                                                     CraftingRecipe craftingRecipe,
                                                     CraftingInput input);

    void onItemCrafted(Player player, ItemStack craftedStack, CraftingContainer container);

    Player getFakePlayer(ServerLevel level, @Nullable UUID playerId);

    boolean canBreakBlock(Level level, BlockPos pos, BlockState state, Player player);

    boolean placeBlock(Level level, BlockPos pos, Direction direction, Player player, ItemStack stack);

    boolean placeFluid(Level level, BlockPos pos, Direction direction, Player player, FluidResource fluidResource);

    ItemStack getBlockAsItemStack(Block block,
                                  BlockState state,
                                  Direction direction,
                                  LevelReader level,
                                  BlockPos pos,
                                  Player player);

    Optional<SoundEvent> getBucketPickupSound(LiquidBlock liquidBlock, BlockState state);

    List<ClientTooltipComponent> processTooltipComponents(
        ItemStack stack,
        GuiGraphicsExtractor graphics,
        int mouseX,
        @SuppressWarnings("OptionalUsedAsFieldOrParameterType") Optional<TooltipComponent> imageComponent,
        List<Component> components
    );

    Optional<EnergyStorage> getEnergyStorage(ItemStack stack, EnergyItemContext context);

    <T extends CustomPacketPayload> void sendPacketToServer(T packet);

    <T extends CustomPacketPayload> void sendPacketToClient(ServerPlayer player, T packet);

    @Nullable
    NetworkNodeContainerProvider getContainerProvider(Level level, BlockPos pos, @Nullable Direction direction);

    @Nullable
    NetworkNodeContainerProvider getContainerProviderSafely(Level level, BlockPos pos, @Nullable Direction direction);

    void setSlotY(Slot slot, int y);

    void requestModelDataUpdateOnClient(BlockEntity blockEntity, boolean updateChunk);

    void updateImageHeight(AbstractContainerScreen<?> screen, int height);

    RecipeProvider getClientRecipeProvider(Level level);

    void setClientRecipeProvider(RecipeProvider recipeProvider);

    void resetSlots(AbstractContainerMenu containerMenu);

    PatternProviderExternalPatternSinkFactory getPatternProviderExternalPatternSinkFactory();

    GridResourceType getItemGridResourceType();

    GridResourceType getFluidGridResourceType();

    Path getGameDirectory();

    <T> Ingredient createIngredientWithComponent(ItemLike item, DataComponentType<T> type, T value);
}
