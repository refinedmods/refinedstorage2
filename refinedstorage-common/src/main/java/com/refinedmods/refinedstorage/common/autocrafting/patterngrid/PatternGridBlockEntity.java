package com.refinedmods.refinedstorage.common.autocrafting.patterngrid;

import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceContainer;
import com.refinedmods.refinedstorage.common.autocrafting.PatternItem;
import com.refinedmods.refinedstorage.common.autocrafting.PatternState;
import com.refinedmods.refinedstorage.common.content.BlockEntities;
import com.refinedmods.refinedstorage.common.content.ContentNames;
import com.refinedmods.refinedstorage.common.content.DataComponents;
import com.refinedmods.refinedstorage.common.content.Items;
import com.refinedmods.refinedstorage.common.grid.AbstractGridBlockEntity;
import com.refinedmods.refinedstorage.common.grid.AbstractGridContainerMenu;
import com.refinedmods.refinedstorage.common.support.FilteredContainer;
import com.refinedmods.refinedstorage.common.support.containermenu.NetworkNodeExtendedMenuProvider;
import com.refinedmods.refinedstorage.common.support.network.PlatformNetworkNodeTypes;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
import com.refinedmods.refinedstorage.common.support.resource.ResourceContainerData;
import com.refinedmods.refinedstorage.common.support.resource.ResourceContainerImpl;

import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamEncoder;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.support.resource.ResourceContainerImpl.setResourceContainerData;

public class PatternGridBlockEntity extends AbstractGridBlockEntity
    implements Clearable, NetworkNodeExtendedMenuProvider<PatternGridData>, PatternGrid {
    private final PatternGridState patternGridState = new PatternGridState(
        this::setChanged,
        this::getLevel,
        mainNetworkNode::getNetwork
    );

    public PatternGridBlockEntity(final BlockPos pos, final BlockState state) {
        super(
            BlockEntities.INSTANCE.getPatternGrid(),
            pos,
            state,
            PlatformNetworkNodeTypes.PATTERN_GRID,
            Platform.INSTANCE.getConfig().getPatternGrid().getEnergyUsage()
        );
    }

    @Override
    public FilteredContainer getPatternInput() {
        return patternGridState.getPatternInput();
    }

    @Override
    public FilteredContainer getPatternOutput() {
        return patternGridState.getPatternOutput();
    }

    @Override
    public PatternType getPatternType() {
        return patternGridState.getPatternType();
    }

    @Override
    public void setPatternType(final PatternType patternType) {
        patternGridState.setPatternType(patternType);
    }

    @Override
    public Container getCraftingMatrix() {
        return patternGridState.getCraftingMatrix();
    }

    @Override
    public Container getCraftingResult() {
        return patternGridState.getCraftingResult();
    }

    @Override
    public boolean isFuzzyMode() {
        return patternGridState.isFuzzyMode();
    }

    @Override
    public void setFuzzyMode(final boolean fuzzyMode) {
        patternGridState.setFuzzyMode(fuzzyMode);
    }

    @Override
    public ProcessingInputContainer getProcessingInput() {
        return patternGridState.getProcessingInput();
    }

    @Override
    public ResourceContainer getProcessingOutput() {
        return patternGridState.getProcessingOutput();
    }

    @Override
    public StonecutterInputContainer getStonecutterInput() {
        return patternGridState.getStonecutterInput();
    }

    @Override
    public int getStonecutterSelectedRecipe() {
        return patternGridState.getStonecutterSelectedRecipe();
    }

    @Override
    public void setStonecutterSelectedRecipe(final int index) {
        patternGridState.setStonecutterSelectedRecipe(index);
    }

    @Override
    public Container getSmithingTableMatrix() {
        return patternGridState.getSmithingTableMatrix();
    }

    @Override
    public Container getSmithingTableResult() {
        return patternGridState.getSmithingTableResult();
    }

    @Override
    public void clear() {
        patternGridState.clear();
    }

    @Override
    public void createPattern() {
        patternGridState.createPattern();
    }

    @Override
    public void copyPattern(final ItemStack stack) {
        patternGridState.copyPattern(stack);
    }

    @Override
    public void transferCraftingRecipe(final Player player, final List<List<ItemResource>> recipe) {
        patternGridState.transferCraftingRecipe(player, recipe);
    }

    @Override
    public void transferProcessingRecipe(final Player player,
                                         final List<List<ResourceAmount>> inputs,
                                         final List<List<ResourceAmount>> outputs) {
        patternGridState.transferProcessingRecipe(player, inputs, outputs);
    }

    @Override
    public void transferStonecutterRecipe(final ItemResource input, final ItemResource selectedOutput) {
        patternGridState.transferStonecutterRecipe(input, selectedOutput);
    }

    @Override
    public void transferSmithingTableRecipe(final Player player,
                                            final List<ItemResource> templates,
                                            final List<ItemResource> bases,
                                            final List<ItemResource> additions) {
        patternGridState.transferSmithingTableRecipe(player, templates, bases, additions);
    }

    @Override
    public void saveAdditional(final ValueOutput output) {
        super.saveAdditional(output);
        patternGridState.store(output);
    }

    @Override
    public void loadAdditional(final ValueInput input) {
        super.loadAdditional(input);
        patternGridState.load(input);
    }

    @Override
    public void setLevel(final Level level) {
        super.setLevel(level);
        patternGridState.updateRecipes(level);
    }

    @Override
    public Component getName() {
        return overrideName(ContentNames.PATTERN_GRID);
    }

    @Override
    @Nullable
    public AbstractGridContainerMenu createMenu(final int syncId, final Inventory inventory, final Player player) {
        return new PatternGridContainerMenu(syncId, inventory, this);
    }

    @Override
    public PatternGridData getMenuData() {
        return PatternGridData.of(this);
    }

    @Override
    public StreamEncoder<RegistryFriendlyByteBuf, PatternGridData> getMenuCodec() {
        return PatternGridData.STREAM_CODEC;
    }

    @Override
    public void preRemoveSideEffects(final BlockPos pos, final BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null) {
            final NonNullList<ItemStack> drops = NonNullList.create();
            drops.add(patternGridState.getPatternInput().getItem(0));
            drops.add(patternGridState.getPatternOutput().getItem(0));
            Containers.dropContents(level, pos, drops);
        }
    }

    @Override
    public final void clearContent() {
        patternGridState.getPatternInput().clearContent();
        patternGridState.getPatternOutput().clearContent();
    }

    public static ItemStack createPatternStack(final PatternType patternType) {
        final ItemStack result = new ItemStack(Items.INSTANCE.getPattern());
        final PatternState patternState = new PatternState(UUID.randomUUID(), patternType);
        result.set(DataComponents.INSTANCE.getPatternState(), patternState);
        return result;
    }

    static boolean isValidPattern(final ItemStack stack) {
        return stack.getItem() instanceof PatternItem;
    }

    static ProcessingMatrixInputResourceContainer createProcessingMatrixInputContainer() {
        return new ProcessingMatrixInputResourceContainer(
            81,
            PatternGridBlockEntity::getProcessingPatternLimit,
            RefinedStorageApi.INSTANCE.getItemResourceFactory(),
            RefinedStorageApi.INSTANCE.getAlternativeResourceFactories()
        );
    }

    static ProcessingMatrixInputResourceContainer createProcessingMatrixInputContainer(final ProcessingInputData data) {
        final ProcessingMatrixInputResourceContainer filterContainer = createProcessingMatrixInputContainer();
        setResourceContainerData(data.resourceContainerData().resources(), filterContainer);
        for (int i = 0; i < data.allowedTagIds().size(); ++i) {
            filterContainer.setAllowedTagIds(i, data.allowedTagIds().get(i));
        }
        return filterContainer;
    }

    static ResourceContainer createProcessingMatrixOutputContainer() {
        return new ResourceContainerImpl(
            81,
            PatternGridBlockEntity::getProcessingPatternLimit,
            RefinedStorageApi.INSTANCE.getItemResourceFactory(),
            RefinedStorageApi.INSTANCE.getAlternativeResourceFactories()
        );
    }

    static ResourceContainer createProcessingMatrixOutputContainer(final ResourceContainerData data) {
        final ResourceContainer filterContainer = createProcessingMatrixOutputContainer();
        setResourceContainerData(data.resources(), filterContainer);
        return filterContainer;
    }

    private static long getProcessingPatternLimit(final ResourceKey resource) {
        return resource instanceof PlatformResourceKey platformResource
            ? platformResource.getProcessingPatternLimit()
            : 1;
    }
}
