package com.refinedmods.refinedstorage.api.autocrafting.calculation;

import com.refinedmods.refinedstorage.api.autocrafting.Ingredient;
import com.refinedmods.refinedstorage.api.autocrafting.Pattern;
import com.refinedmods.refinedstorage.api.autocrafting.PatternRepository;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.resource.list.MutableResourceList;
import com.refinedmods.refinedstorage.api.resource.list.MutableResourceListImpl;
import com.refinedmods.refinedstorage.api.storage.root.RootStorage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import static java.util.Objects.requireNonNull;

class CraftingTree<T> {
    private final Pattern pattern;
    private final Amount amount;
    private final PatternRepository patternRepository;
    private final CraftingCalculatorListener<T> listener;
    private final Set<Pattern> activePatterns;
    private final MutableResourceList reusableResources;
    private final MutableResourceList reusedResources;
    private CraftingState craftingState;

    private CraftingTree(final Pattern pattern,
                         final CraftingState craftingState,
                         final Amount amount,
                         final PatternRepository patternRepository,
                         final CraftingCalculatorListener<T> listener,
                         final Set<Pattern> activePatterns) {
        this.pattern = pattern;
        this.craftingState = craftingState;
        this.amount = amount;
        this.patternRepository = patternRepository;
        this.listener = listener;
        this.activePatterns = activePatterns;
        this.reusableResources = MutableResourceListImpl.create();
        pattern.layout().byproducts().forEach(reusableResources::add);
        this.reusedResources = MutableResourceListImpl.create();
    }

    static <T> CraftingTree<T> root(final Pattern pattern,
                                    final RootStorage rootStorage,
                                    final Amount amount,
                                    final PatternRepository patternRepository,
                                    final CraftingCalculatorListener<T> listener) {
        final CraftingState craftingState = CraftingState.of(rootStorage);
        return new CraftingTree<>(pattern, craftingState, amount, patternRepository, listener, new HashSet<>());
    }

    static <T> CraftingTree<T> child(final Pattern pattern,
                                     final CraftingState parentState,
                                     final ResourceKey resource,
                                     final Amount amount,
                                     final PatternRepository patternRepository,
                                     final CraftingCalculatorListener<T> listener,
                                     final Set<Pattern> activePatterns) {
        final CraftingCalculatorListener<T> childListener = listener.childCalculationStarted(
            pattern,
            resource,
            amount
        );
        final CraftingState childState = parentState.copy();
        return new CraftingTree<>(pattern, childState, amount, patternRepository, childListener, activePatterns);
    }

    CalculationResult calculate(final CancellationToken cancellationToken) throws CancellationException {
        if (cancellationToken.isCancelled()) {
            throw new CancellationException();
        }
        if (!activePatterns.add(pattern)) {
            throw new PatternCycleDetectedException(pattern);
        }
        CalculationResult result = CalculationResult.SUCCESS;
        final List<Ingredient> ingredients = pattern.layout().ingredients();
        for (final int ingredientIndex : getIngredientCalculationOrder(ingredients)) {
            final Ingredient ingredient = ingredients.get(ingredientIndex);
            final IngredientState ingredientState = new IngredientState(ingredient, craftingState);
            final CalculationResult ingredientResult = calculateIngredient(ingredientIndex, ingredientState,
                cancellationToken);
            if (ingredientResult == CalculationResult.MISSING_RESOURCES) {
                result = CalculationResult.MISSING_RESOURCES;
                if (!listener.requiresFullMissingResourcesCalculation()) {
                    break; // exit early, this subtree does not succeed
                }
            }
        }
        craftingState.addOutputsToInternalStorage(pattern, amount);
        reusedResources.copyState().forEach(craftingState::addToInternalStorage);
        activePatterns.remove(pattern);
        return result;
    }

    /**
     * Ingredients that can be reused are calculated last.
     * That way, the child calculations of the other ingredients can still use a reusable resource that
     * this pattern will reserve, as they give it back once they are done.
     *
     * @param ingredients the ingredients
     * @return the ingredient indices in calculation order
     */
    private List<Integer> getIngredientCalculationOrder(final List<Ingredient> ingredients) {
        final List<Integer> order = new ArrayList<>(ingredients.size());
        final List<Integer> reusable = new ArrayList<>();
        for (int ingredientIndex = 0; ingredientIndex < ingredients.size(); ++ingredientIndex) {
            final boolean isReusable = ingredients.get(ingredientIndex).inputs().stream()
                .anyMatch(input -> reusableResources.get(input) > 0);
            if (isReusable) {
                reusable.add(ingredientIndex);
            } else {
                order.add(ingredientIndex);
            }
        }
        order.addAll(reusable);
        return order;
    }

    private CalculationResult calculateIngredient(final int ingredientIndex, final IngredientState ingredientState,
                                                  final CancellationToken cancellationToken)
        throws CancellationException {
        CraftingState.ResourceState resourceState = ingredientState.get();
        long remaining = ingredientState.amount() * amount.iterations();
        if (remaining < 0) {
            throw new NumberOverflowDuringCalculationException();
        }
        while (remaining > 0) {
            final ResourceKey resource = resourceState.resource();
            final long reusable = getReusableAmount(resource, remaining);
            final long required = reusable > 0 ? reusable : remaining;
            final long taken = take(ingredientIndex, resourceState, required);
            remaining = reduceRemaining(resource, reusable > 0, remaining, taken);
            if (taken < required) {
                final long missing = getMissingAmount(remaining, required - taken);
                final CraftingState.ResourceState newState = tryCalculateChild(
                    ingredientState,
                    resourceState,
                    required - taken,
                    missing,
                    cancellationToken
                );
                if (newState == null) {
                    craftingState.extractFromInternalStorage(resource, missing);
                    listener.ingredientUsed(pattern, ingredientIndex, resource, missing);
                    return CalculationResult.MISSING_RESOURCES;
                }
                resourceState = newState;
            }
        }
        return CalculationResult.SUCCESS;
    }

    private long take(final int ingredientIndex, final CraftingState.ResourceState resourceState, final long required) {
        long stillRequired = required;
        if (resourceState.isInInternalStorage()) {
            final long toTake = Math.min(stillRequired, resourceState.inInternalStorage());
            craftingState.extractFromInternalStorage(resourceState.resource(), toTake);
            listener.ingredientUsed(pattern, ingredientIndex, resourceState.resource(), toTake);
            stillRequired -= toTake;
        }
        if (stillRequired > 0 && resourceState.isInStorage()) {
            final long toTake = Math.min(stillRequired, resourceState.inStorage());
            craftingState.extractFromStorage(resourceState.resource(), toTake);
            listener.ingredientExtractedFromStorage(resourceState.resource(), toTake);
            listener.ingredientUsed(pattern, ingredientIndex, resourceState.resource(), toTake);
            stillRequired -= toTake;
        }
        return required - stillRequired;
    }

    /**
     * A resource that the pattern gives back unchanged as a byproduct is not used up by an iteration.
     * One unit of it can therefore cover the same ingredient slot for all the iterations.
     *
     * @param resource  the resource
     * @param remaining the amount still needed when the resource is used up by every iteration
     * @return the amount of the resource to reserve for all the remaining iterations, or 0 if it isn't reusable
     */
    private long getReusableAmount(final ResourceKey resource, final long remaining) {
        return Math.min(reusableResources.get(resource), Math.ceilDiv(remaining, amount.iterations()));
    }

    private long reduceRemaining(final ResourceKey resource,
                                 final boolean reusable,
                                 final long remaining,
                                 final long taken) {
        if (!reusable) {
            return remaining - taken;
        }
        if (taken > 0) {
            reusableResources.remove(resource, taken);
            reusedResources.add(resource, taken);
        }
        return coverWithReusable(remaining, taken);
    }

    /**
     * Calculates the amount that is missing when the required amount couldn't be found.
     * If the required amount was a reusable amount, the iterations it would have covered are missing as well.
     *
     * @param remaining     the amount still needed when the resource is used up by every iteration
     * @param stillRequired the amount that couldn't be found
     * @return the missing amount
     */
    private long getMissingAmount(final long remaining, final long stillRequired) {
        return stillRequired + coverWithReusable(remaining, stillRequired);
    }

    private long coverWithReusable(final long remaining, final long reusableAmount) {
        return Math.max(0, remaining - (reusableAmount * amount.iterations()));
    }

    private CraftingState.@Nullable ResourceState tryCalculateChild(final IngredientState ingredientState,
                                                                    final CraftingState.ResourceState resourceState,
                                                                    final long remaining,
                                                                    final long missing,
                                                                    final CancellationToken cancellationToken)
        throws CancellationException {
        final Collection<Pattern> childPatterns = patternRepository.getByOutput(resourceState.resource());
        if (!childPatterns.isEmpty()) {
            return calculateChild(ingredientState, remaining, childPatterns, resourceState, cancellationToken);
        }
        return ingredientState.cycle()
            .orElseGet(() -> {
                listener.ingredientsExhausted(resourceState.resource(), missing);
                return null;
            });
    }

    private CraftingState.@Nullable ResourceState calculateChild(final IngredientState ingredientState,
                                                                 final long remaining,
                                                                 final Collection<Pattern> childPatterns,
                                                                 final CraftingState.ResourceState resourceState,
                                                                 final CancellationToken cancellationToken)
        throws CancellationException {
        final ChildCalculationResult<T> result = calculateChild(remaining, childPatterns, resourceState,
            cancellationToken);
        if (result.success) {
            this.craftingState = result.childTree.craftingState;
            final CraftingState.ResourceState updatedResourceState = craftingState.getResource(
                resourceState.resource());
            listener.childCalculationCompleted(result.childTree.listener);
            return updatedResourceState;
        }
        return cycleToNextIngredientOrFail(ingredientState, result);
    }

    private ChildCalculationResult<T> calculateChild(final long remaining,
                                                     final Collection<Pattern> childPatterns,
                                                     final CraftingState.ResourceState resourceState,
                                                     final CancellationToken cancellationToken)
        throws CancellationException {
        CraftingTree<T> lastChildTree = null;
        for (final Pattern childPattern : childPatterns) {
            final Amount childAmount = Amount.of(childPattern, resourceState.resource(), remaining);
            final CraftingTree<T> childTree = child(
                childPattern,
                craftingState,
                resourceState.resource(),
                childAmount,
                patternRepository,
                listener,
                activePatterns
            );
            final CalculationResult childResult = childTree.calculate(cancellationToken);
            if (childResult == CalculationResult.MISSING_RESOURCES) {
                lastChildTree = childTree;
                continue;
            }
            return new ChildCalculationResult<>(true, childTree);
        }
        return new ChildCalculationResult<>(false, requireNonNull(lastChildTree));
    }

    private CraftingState.@Nullable ResourceState cycleToNextIngredientOrFail(
        final IngredientState ingredientState,
        final ChildCalculationResult<T> childResult
    ) {
        return ingredientState.cycle().orElseGet(() -> {
            this.craftingState = childResult.childTree.craftingState;
            listener.childCalculationCompleted(childResult.childTree.listener);
            return null;
        });
    }

    private record ChildCalculationResult<T>(boolean success, CraftingTree<T> childTree) {
    }

    enum CalculationResult {
        SUCCESS,
        MISSING_RESOURCES
    }
}
