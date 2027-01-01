package com.refinedmods.refinedstorage.common.autocrafting.patterngrid;

import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.autocrafting.AutocraftingNetworkComponent;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceContainer;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceContainerContents;
import com.refinedmods.refinedstorage.common.autocrafting.CraftingPatternState;
import com.refinedmods.refinedstorage.common.autocrafting.PatternState;
import com.refinedmods.refinedstorage.common.autocrafting.ProcessingPatternState;
import com.refinedmods.refinedstorage.common.autocrafting.SmithingTablePatternState;
import com.refinedmods.refinedstorage.common.autocrafting.StonecutterPatternState;
import com.refinedmods.refinedstorage.common.content.DataComponents;
import com.refinedmods.refinedstorage.common.support.FilteredContainer;
import com.refinedmods.refinedstorage.common.support.RecipeMatrix;
import com.refinedmods.refinedstorage.common.support.network.ResourceSorters;
import com.refinedmods.refinedstorage.common.support.resource.ItemDataLimits;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
import com.refinedmods.refinedstorage.common.support.resource.ResourceCodecs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.SelectableRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.autocrafting.patterngrid.PatternGridBlockEntity.createPatternStack;
import static com.refinedmods.refinedstorage.common.autocrafting.patterngrid.PatternGridBlockEntity.createProcessingMatrixInputContainer;
import static com.refinedmods.refinedstorage.common.autocrafting.patterngrid.PatternGridBlockEntity.createProcessingMatrixOutputContainer;

public class PatternGridState {
    private static final String TAG_CRAFTING_INPUT = "crafting_input";
    private static final String TAG_PATTERN_INPUT = "pattern_input";
    private static final String TAG_PATTERN_OUTPUT = "pattern_output";
    private static final String TAG_PROCESSING_INPUT = "processing_input";
    private static final String TAG_PROCESSING_INPUT_ALLOWED_TAG_IDS = "processing_input_allowed_tag_ids";
    private static final String TAG_PROCESSING_OUTPUT = "processing_output";
    private static final String TAG_FUZZY_MODE = "fuzzy_mode";
    private static final String TAG_PATTERN_TYPE = "processing";
    private static final String TAG_STONECUTTER_INPUT = "stonecutter_input";
    private static final String TAG_STONECUTTER_SELECTED_RECIPE = "stonecutter_selected_recipe";
    private static final String TAG_SMITHING_INPUT = "smithing_input";

    private final Runnable listener;
    private final Supplier<@Nullable Level> levelSupplier;
    private final Supplier<@Nullable Network> networkSupplier;

    private final RecipeMatrix<CraftingRecipe, CraftingInput> craftingRecipe;
    private final ProcessingMatrixInputResourceContainer processingInput = createProcessingMatrixInputContainer();
    private final ResourceContainer processingOutput = createProcessingMatrixOutputContainer();
    private final FilteredContainer patternInput = new FilteredContainer(1, PatternGridBlockEntity::isValidPattern) {
        @Override
        public void setChanged() {
            super.setChanged();
            listener.run();
        }
    };
    private final FilteredContainer patternOutput = new PatternOutputContainer() {
        @Override
        public void setChanged() {
            super.setChanged();
            listener.run();
        }
    };
    private final StonecutterInputContainer stonecutterInput;
    private final RecipeMatrix<SmithingRecipe, SmithingRecipeInput> smithingTableRecipe;

    private boolean fuzzyMode;
    private PatternType patternType = PatternType.CRAFTING;

    public PatternGridState(final Runnable listener,
                            final Supplier<@Nullable Level> levelSupplier,
                            final Supplier<@Nullable Network> networkSupplier) {
        this.listener = listener;
        this.levelSupplier = levelSupplier;
        this.networkSupplier = networkSupplier;
        this.craftingRecipe = RecipeMatrix.crafting(listener, levelSupplier);
        this.smithingTableRecipe = RecipeMatrix.smithingTable(listener, levelSupplier);
        this.stonecutterInput = new StonecutterInputContainer(levelSupplier) {
            @Override
            public void setChanged() {
                super.setChanged();
                listener.run();
            }
        };
        this.processingInput.setListener(listener);
        this.processingOutput.setListener(listener);
    }

    public Container getCraftingMatrix() {
        return craftingRecipe.getMatrix();
    }

    public Container getCraftingResult() {
        return craftingRecipe.getResult();
    }

    public ProcessingInputContainer getProcessingInput() {
        return processingInput;
    }

    public ResourceContainer getProcessingOutput() {
        return processingOutput;
    }

    public FilteredContainer getPatternInput() {
        return patternInput;
    }

    public FilteredContainer getPatternOutput() {
        return patternOutput;
    }

    public StonecutterInputContainer getStonecutterInput() {
        return stonecutterInput;
    }

    public int getStonecutterSelectedRecipe() {
        return stonecutterInput.getSelectedRecipe();
    }

    public void setStonecutterSelectedRecipe(final int index) {
        stonecutterInput.setSelectedRecipe(index);
        listener.run();
    }

    public Container getSmithingTableMatrix() {
        return smithingTableRecipe.getMatrix();
    }

    public Container getSmithingTableResult() {
        return smithingTableRecipe.getResult();
    }

    public boolean isFuzzyMode() {
        return fuzzyMode;
    }

    public void setFuzzyMode(final boolean fuzzyMode) {
        this.fuzzyMode = fuzzyMode;
        listener.run();
    }

    public PatternType getPatternType() {
        return patternType;
    }

    public void setPatternType(final PatternType patternType) {
        this.patternType = patternType;
        listener.run();
    }

    @Deprecated // switch to a codec in 27.1
    public void store(final ValueOutput output) {
        output.store(TAG_PATTERN_INPUT, ItemContainerContents.CODEC,
            ItemContainerContents.fromItems(patternInput.getItems()));
        output.store(TAG_PATTERN_OUTPUT, ItemContainerContents.CODEC,
            ItemContainerContents.fromItems(patternOutput.getItems()));
        output.putBoolean(TAG_FUZZY_MODE, fuzzyMode);
        output.putInt(TAG_PATTERN_TYPE, PatternTypeSettings.getPatternType(patternType));
        output.store(TAG_PROCESSING_INPUT, ResourceCodecs.CONTAINER_CONTENTS_CODEC,
            ResourceContainerContents.of(processingInput));
        output.store(TAG_PROCESSING_INPUT_ALLOWED_TAG_IDS, ProcessingMatrixInputResourceContainer.ALLOWED_TAG_IDS_CODEC,
            processingInput.getAllowedTagIds());
        output.store(TAG_PROCESSING_OUTPUT, ResourceCodecs.CONTAINER_CONTENTS_CODEC,
            ResourceContainerContents.of(processingOutput));
        output.store(TAG_STONECUTTER_INPUT, ItemContainerContents.CODEC,
            ItemContainerContents.fromItems(stonecutterInput.getItems()));
        output.putInt(TAG_STONECUTTER_SELECTED_RECIPE, stonecutterInput.getSelectedRecipe());
        output.store(TAG_SMITHING_INPUT, ItemContainerContents.CODEC,
            ItemContainerContents.fromItems(smithingTableRecipe.getMatrix().getItems()));
        output.store(TAG_CRAFTING_INPUT, ItemContainerContents.CODEC,
            ItemContainerContents.fromItems(craftingRecipe.getMatrix().getItems()));
    }

    @Deprecated // switch to a codec in 27.1
    public void load(final ValueInput input) {
        input.read(TAG_PATTERN_INPUT, ItemContainerContents.CODEC)
            .ifPresent(contents -> contents.copyInto(patternInput.getItems()));
        input.read(TAG_PATTERN_OUTPUT, ItemContainerContents.CODEC)
            .ifPresent(contents -> contents.copyInto(patternOutput.getItems()));
        fuzzyMode = input.getBooleanOr(TAG_FUZZY_MODE, false);
        patternType = input.getInt(TAG_PATTERN_TYPE)
            .map(PatternTypeSettings::getPatternType)
            .orElse(PatternType.CRAFTING);
        input.read(TAG_PROCESSING_INPUT, ResourceCodecs.CONTAINER_CONTENTS_CODEC)
            .ifPresent(processingInput::load);
        input.read(TAG_PROCESSING_INPUT_ALLOWED_TAG_IDS, ProcessingMatrixInputResourceContainer.ALLOWED_TAG_IDS_CODEC)
            .ifPresent(allowedTagIds -> {
                for (int i = 0; i < allowedTagIds.size(); ++i) {
                    final Set<Identifier> ids = allowedTagIds.get(i);
                    processingInput.setAllowedTagIdsSilently(i, ids);
                }
            });
        input.read(TAG_PROCESSING_OUTPUT, ResourceCodecs.CONTAINER_CONTENTS_CODEC)
            .ifPresent(processingOutput::load);
        input.read(TAG_STONECUTTER_INPUT, ItemContainerContents.CODEC)
            .ifPresent(contents -> contents.copyInto(stonecutterInput.getItems()));
        input.getInt(TAG_STONECUTTER_SELECTED_RECIPE).ifPresent(stonecutterInput::setSelectedRecipe);
        input.read(TAG_SMITHING_INPUT, ItemContainerContents.CODEC).ifPresent(smithingTableRecipe::load);
        input.read(TAG_CRAFTING_INPUT, ItemContainerContents.CODEC).ifPresent(craftingRecipe::load);
    }

    public void updateRecipes(final Level level) {
        craftingRecipe.updateResult(level);
        stonecutterInput.updateRecipes(level);
        smithingTableRecipe.updateResult(level);
    }

    public void clear() {
        final Level level = levelSupplier.get();
        if (level == null) {
            return;
        }
        switch (patternType) {
            case CRAFTING -> craftingRecipe.clear(level);
            case PROCESSING -> clearProcessing();
            case STONECUTTER -> stonecutterInput.clearContent();
            case SMITHING_TABLE -> smithingTableRecipe.clear(level);
        }
        listener.run();
    }

    private void clearProcessing() {
        processingInput.clear();
        processingOutput.clear();
    }

    public boolean createPattern() {
        final Level level = levelSupplier.get();
        if (level == null || !isPatternAvailable()) {
            return false;
        }
        final ItemStack result = switch (patternType) {
            case CRAFTING -> createCraftingPattern();
            case PROCESSING -> createProcessingPattern();
            case STONECUTTER -> createStonecutterPattern();
            case SMITHING_TABLE -> createSmithingTablePattern();
        };
        if (result == null || ItemDataLimits.isExceeded(result, level.registryAccess())) {
            return false;
        }
        final boolean shouldExtractInputPattern = patternOutput.getItem(0).isEmpty();
        if (shouldExtractInputPattern) {
            patternInput.removeItem(0, 1);
        }
        patternOutput.setItem(0, result);
        return true;
    }

    private boolean isPatternAvailable() {
        return !patternInput.getItem(0).isEmpty() || !patternOutput.getItem(0).isEmpty();
    }

    @Nullable
    private ItemStack createCraftingPattern() {
        if (!craftingRecipe.hasResult()) {
            return null;
        }
        final ItemStack result = createPatternStack(PatternType.CRAFTING);
        final CraftingPatternState state = new CraftingPatternState(
            fuzzyMode,
            craftingRecipe.getMatrix().asPositionedCraftInput()
        );
        result.set(DataComponents.INSTANCE.getCraftingPatternState(), state);
        return result;
    }

    @Nullable
    private ItemStack createProcessingPattern() {
        if (processingInput.isEmpty() || processingOutput.isEmpty()) {
            return null;
        }
        final ItemStack result = createPatternStack(PatternType.PROCESSING);
        final List<Optional<ProcessingPatternState.ProcessingIngredient>> ingredients = new ArrayList<>();
        for (int i = 0; i < processingInput.size(); ++i) {
            ingredients.add(processingInput.getIngredient(i));
        }
        final List<Optional<ResourceAmount>> outputs = new ArrayList<>();
        for (int i = 0; i < processingOutput.size(); ++i) {
            outputs.add(Optional.ofNullable(processingOutput.get(i)));
        }
        final ProcessingPatternState patternProcessingState = new ProcessingPatternState(
            ingredients,
            outputs
        );
        result.set(DataComponents.INSTANCE.getProcessingPatternState(), patternProcessingState);
        return result;
    }

    @Nullable
    private ItemStack createStonecutterPattern() {
        if (stonecutterInput.getItem(0).isEmpty() || !stonecutterInput.hasSelectedRecipe()) {
            return null;
        }
        final ItemStack input = stonecutterInput.getItem(0);
        final List<SelectableRecipe.SingleInputEntry<StonecutterRecipe>> recipes =
            stonecutterInput.getRecipes().entries();
        final int selectedRecipe = stonecutterInput.getSelectedRecipe();
        if (selectedRecipe < 0 || selectedRecipe >= recipes.size()) {
            return null;
        }
        return recipes.get(selectedRecipe).recipe().recipe().map(holder -> {
            final ItemStack selectedOutput = holder.value().assemble(new SingleRecipeInput(input));
            if (selectedOutput.isEmpty()) {
                return null;
            }
            final ItemStack result = createPatternStack(PatternType.STONECUTTER);
            final StonecutterPatternState state = new StonecutterPatternState(
                ItemResource.ofItemStack(input),
                ItemResource.ofItemStack(selectedOutput)
            );
            result.set(DataComponents.INSTANCE.getStonecutterPatternState(), state);
            return result;
        }).orElse(null);
    }

    @Nullable
    private ItemStack createSmithingTablePattern() {
        if (!smithingTableRecipe.hasResult()) {
            return null;
        }
        final ItemStack result = createPatternStack(PatternType.SMITHING_TABLE);
        final SmithingTablePatternState state = new SmithingTablePatternState(
            ItemResource.ofItemStack(smithingTableRecipe.getMatrix().getItem(0)),
            ItemResource.ofItemStack(smithingTableRecipe.getMatrix().getItem(1)),
            ItemResource.ofItemStack(smithingTableRecipe.getMatrix().getItem(2))
        );
        result.set(DataComponents.INSTANCE.getSmithingTablePatternState(), state);
        return result;
    }

    public void copyPattern(final ItemStack stack) {
        final PatternState patternState = stack.get(DataComponents.INSTANCE.getPatternState());
        if (patternState == null) {
            return;
        }
        this.patternType = patternState.type();
        switch (patternState.type()) {
            case CRAFTING -> {
                final CraftingPatternState state = stack.get(DataComponents.INSTANCE.getCraftingPatternState());
                if (state != null) {
                    copyCraftingPattern(state);
                }
            }
            case PROCESSING -> {
                final ProcessingPatternState state = stack.get(DataComponents.INSTANCE.getProcessingPatternState());
                if (state != null) {
                    copyProcessingPattern(state);
                }
            }
            case STONECUTTER -> {
                final StonecutterPatternState state = stack.get(DataComponents.INSTANCE.getStonecutterPatternState());
                if (state != null) {
                    copyStonecutterPattern(state);
                }
            }
            case SMITHING_TABLE -> {
                final SmithingTablePatternState state = stack.get(
                    DataComponents.INSTANCE.getSmithingTablePatternState()
                );
                if (state != null) {
                    copySmithingTablePattern(state);
                }
            }
        }
        listener.run();
    }

    private void copyCraftingPattern(final CraftingPatternState state) {
        this.fuzzyMode = state.fuzzyMode();
        craftingRecipe.getMatrix().clearContent();
        final CraftingInput.Positioned positionedInput = state.input();
        final int left = positionedInput.left();
        final int top = positionedInput.top();
        final CraftingInput input = positionedInput.input();
        for (int x = 0; x < input.width(); ++x) {
            for (int y = 0; y < input.height(); ++y) {
                final int matrixIndex = x + left + (y + top) * craftingRecipe.getMatrix().getWidth();
                final int recipeIndex = x + y * input.width();
                final ItemStack stack = input.getItem(recipeIndex);
                craftingRecipe.getMatrix().setItem(matrixIndex, stack);
            }
        }
        final Level level = levelSupplier.get();
        if (level != null) {
            craftingRecipe.updateResult(level);
        }
    }

    private void copyProcessingPattern(final ProcessingPatternState state) {
        clearProcessing();
        for (int i = 0; i < state.ingredients().size(); ++i) {
            final int ii = i;
            state.ingredients().get(i).ifPresent(processingIngredient -> processingInput.set(ii, processingIngredient));
        }
        for (int i = 0; i < state.outputs().size(); ++i) {
            final int ii = i;
            state.outputs().get(i).ifPresent(amount -> processingOutput.set(ii, amount));
        }
    }

    private void copyStonecutterPattern(final StonecutterPatternState state) {
        final ItemResource input = state.input();
        final ItemResource selectedOutput = state.selectedOutput();
        setStonecutterInputAndSelectedRecipe(input.toItemStack(), selectedOutput.toItemStack());
    }

    private void setStonecutterInputAndSelectedRecipe(final ItemStack input, final ItemStack selectedOutput) {
        final Level level = levelSupplier.get();
        if (level == null) {
            return;
        }
        stonecutterInput.clearContent();
        stonecutterInput.setSelectedRecipe(-1);
        stonecutterInput.setItem(0, input);
        final ContextMap context = SlotDisplayContext.fromLevel(level);
        for (int i = 0; i < stonecutterInput.getRecipes().size(); ++i) {
            final ItemStack result = stonecutterInput.getRecipes().entries().get(i).recipe().optionDisplay()
                .resolveForFirstStack(context);
            if (ItemStack.isSameItemSameComponents(result, selectedOutput)) {
                stonecutterInput.setSelectedRecipe(i);
                return;
            }
        }
    }

    private void copySmithingTablePattern(final SmithingTablePatternState state) {
        final ItemResource template = state.template();
        final ItemResource base = state.base();
        final ItemResource addition = state.addition();
        setSmithingTableInput(template.toItemStack(), base.toItemStack(), addition.toItemStack());
    }

    private void setSmithingTableInput(final ItemStack template, final ItemStack base, final ItemStack addition) {
        smithingTableRecipe.getMatrix().clearContent();
        smithingTableRecipe.getMatrix().setItem(0, template);
        smithingTableRecipe.getMatrix().setItem(1, base);
        smithingTableRecipe.getMatrix().setItem(2, addition);
        final Level level = levelSupplier.get();
        if (level != null) {
            smithingTableRecipe.updateResult(level);
        }
    }

    public void transferCraftingRecipe(final Player player, final List<List<ItemResource>> recipe) {
        final Comparator<ItemResource> sorter = createSorter(player, r -> r);
        getCraftingMatrix().clearContent();
        for (int i = 0; i < getCraftingMatrix().getContainerSize(); ++i) {
            if (i >= recipe.size()) {
                break;
            }
            final List<ItemResource> possibilities = recipe.get(i);
            if (!possibilities.isEmpty()) {
                possibilities.sort(sorter);
                getCraftingMatrix().setItem(i, possibilities.getFirst().toItemStack());
            }
        }
        setPatternType(PatternType.CRAFTING);
    }

    public void transferProcessingRecipe(final Player player,
                                         final List<List<ResourceAmount>> inputs,
                                         final List<List<ResourceAmount>> outputs) {
        final Comparator<ResourceAmount> sorter = createSorter(player, ResourceAmount::resource);
        getProcessingInput().clear();
        transferProcessingRecipe(inputs, getProcessingInput(), sorter);
        getProcessingOutput().clear();
        transferProcessingRecipe(outputs, getProcessingOutput(), sorter);
        setPatternType(PatternType.PROCESSING);
    }

    private void transferProcessingRecipe(final List<List<ResourceAmount>> recipe,
                                          final ResourceContainer container,
                                          final Comparator<ResourceAmount> sorter) {
        for (int i = 0; i < container.size(); ++i) {
            if (i >= recipe.size()) {
                break;
            }
            final List<ResourceAmount> possibilities = recipe.get(i);
            if (!possibilities.isEmpty()) {
                possibilities.sort(sorter);
                container.set(i, possibilities.getFirst());
            }
        }
    }

    public void transferStonecutterRecipe(final ItemResource input, final ItemResource selectedOutput) {
        setStonecutterInputAndSelectedRecipe(input.toItemStack(), selectedOutput.toItemStack());
        setPatternType(PatternType.STONECUTTER);
    }

    public void transferSmithingTableRecipe(final Player player,
                                            final List<ItemResource> templates,
                                            final List<ItemResource> bases,
                                            final List<ItemResource> additions) {
        if (templates.isEmpty() || bases.isEmpty() || additions.isEmpty()) {
            return;
        }
        final Comparator<ItemResource> sorter = createSorter(player, r -> r);
        templates.sort(sorter);
        bases.sort(sorter);
        additions.sort(sorter);
        final ItemResource template = templates.getFirst();
        final ItemResource base = bases.getFirst();
        final ItemResource addition = additions.getFirst();
        setSmithingTableInput(template.toItemStack(), base.toItemStack(), addition.toItemStack());
        setPatternType(PatternType.SMITHING_TABLE);
    }

    private <T> Comparator<T> createSorter(final Player player, final Function<T, ResourceKey> resourceExtractor) {
        final Network network = networkSupplier.get();
        return ResourceSorters.create(
            network != null ? network.getComponent(StorageNetworkComponent.class) : null,
            network != null
                ? network.getComponent(AutocraftingNetworkComponent.class).getPatterns()
                : Collections.emptySet(),
            player.getInventory(),
            resourceExtractor
        );
    }
}
