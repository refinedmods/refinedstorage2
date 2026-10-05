package com.refinedmods.refinedstorage.common.autocrafting;

import com.refinedmods.refinedstorage.api.autocrafting.Ingredient;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.RefinedStorageClientApi;

import java.util.List;
import java.util.Locale;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class PatternSearch {
    private PatternSearch() {
    }

    public static String normalizeQuery(final String query) {
        return query.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean hasInput(final ItemStack patternStack, final Level level, final String normalizedQuery) {
        return RefinedStorageApi.INSTANCE.getPattern(patternStack, level).map(
            pattern -> hasIngredient(pattern.layout().ingredients(), normalizedQuery)
        ).orElse(false);
    }

    public static boolean hasOutput(final ItemStack patternStack, final Level level, final String normalizedQuery) {
        return RefinedStorageApi.INSTANCE.getPattern(patternStack, level).map(
            pattern -> hasResource(pattern.layout().outputs(), normalizedQuery)
        ).orElse(false);
    }

    private static boolean hasIngredient(final List<Ingredient> ingredients, final String normalizedQuery) {
        return ingredients.stream().flatMap(i -> i.inputs().stream()).anyMatch(key ->
            matches(key, normalizedQuery));
    }

    private static boolean hasResource(final List<ResourceAmount> resources, final String normalizedQuery) {
        return resources.stream().map(ResourceAmount::resource).anyMatch(key -> matches(key, normalizedQuery));
    }

    private static boolean matches(final ResourceKey key, final String normalizedQuery) {
        return RefinedStorageClientApi.INSTANCE.getResourceRendering(key.getClass())
            .getDisplayName(key)
            .getString()
            .toLowerCase(Locale.ROOT)
            .trim()
            .contains(normalizedQuery);
    }
}
