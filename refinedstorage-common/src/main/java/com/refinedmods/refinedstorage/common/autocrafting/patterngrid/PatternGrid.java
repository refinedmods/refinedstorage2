package com.refinedmods.refinedstorage.common.autocrafting.patterngrid;

import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.common.api.grid.Grid;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceContainer;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;

import java.util.List;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public interface PatternGrid extends Grid {
    Container getPatternInput();

    Container getPatternOutput();

    PatternType getPatternType();

    void setPatternType(PatternType patternType);

    Container getCraftingMatrix();

    Container getCraftingResult();

    boolean isFuzzyMode();

    void setFuzzyMode(boolean fuzzyMode);

    ProcessingInputContainer getProcessingInput();

    ResourceContainer getProcessingOutput();

    StonecutterInputContainer getStonecutterInput();

    int getStonecutterSelectedRecipe();

    void setStonecutterSelectedRecipe(int index);

    Container getSmithingTableMatrix();

    Container getSmithingTableResult();

    void clear();

    void createPattern();

    void copyPattern(ItemStack stack);

    void transferCraftingRecipe(Player player, List<List<ItemResource>> recipe);

    void transferProcessingRecipe(Player player,
                                  List<List<ResourceAmount>> inputs,
                                  List<List<ResourceAmount>> outputs);

    void transferStonecutterRecipe(ItemResource input, ItemResource selectedOutput);

    void transferSmithingTableRecipe(Player player,
                                     List<ItemResource> templates,
                                     List<ItemResource> bases,
                                     List<ItemResource> additions);
}
