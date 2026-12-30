package com.refinedmods.refinedstorage.neoforge.datagen.recipe;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagLoader;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.StringDecomposer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.item.crafting.display.StonecutterRecipeDisplay;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.MOD_ID;

public class RecipeDocsProvider implements DataProvider {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String LANGUAGE_FILE = "lang/en_us.json";
    private static final Set<String> DOCUMENTED_NAMESPACES = Set.of(Identifier.DEFAULT_NAMESPACE, MOD_ID);

    private final PackOutput packOutput;
    private final CompletableFuture<HolderLookup.Provider> registries;
    private final ResourceManager dataResourceManager;
    private final ResourceManager assetsResourceManager;
    private final Path outputFile;

    public RecipeDocsProvider(final PackOutput packOutput,
                              final CompletableFuture<HolderLookup.Provider> registries,
                              final ResourceManager dataResourceManager,
                              final ResourceManager assetsResourceManager,
                              final Path outputFile) {
        this.packOutput = packOutput;
        this.registries = registries;
        this.dataResourceManager = dataResourceManager;
        this.assetsResourceManager = assetsResourceManager;
        this.outputFile = outputFile;
    }

    @Override
    public CompletableFuture<?> run(final CachedOutput cache) {
        return registries.thenAccept(lookup -> {
            final Map<Identifier, Recipe<?>> recipes = collectRecipes(lookup);
            final Map<Identifier, List<String>> itemTags = loadItemTags();
            final Map<String, String> translations = loadTranslations();
            final Exporter exporter = new Exporter(itemTags);
            final List<RecipeDoc> recipeDocs = new ArrayList<>();
            recipes.forEach((id, recipe) -> recipe.display().forEach(display ->
                recipeDocs.add(exporter.export(id.toString(), display))));
            final Map<String, ItemDoc> items = new TreeMap<>();
            exporter.referencedItems.forEach(itemId ->
                items.put(itemId, new ItemDoc(resolveName(itemId, translations))));
            write(new RecipeDocs(items, recipeDocs));
        });
    }

    private static Map<Identifier, Recipe<?>> collectRecipes(final HolderLookup.Provider lookup) {
        final Map<Identifier, Recipe<?>> recipes = new TreeMap<>();
        final RecipeOutput output = new RecipeOutput() {
            @Override
            public void accept(final ResourceKey<Recipe<?>> key,
                               final Recipe<?> recipe,
                               @Nullable final AdvancementHolder advancement,
                               final ICondition... conditions) {
                recipes.put(key.identifier(), recipe);
            }

            @Override
            public Advancement.Builder advancement() {
                return Advancement.Builder.recipeAdvancement();
            }

            @Override
            public void includeRootAdvancement() {
            }
        };
        new MainRecipeProvider(lookup, output).buildRecipes();
        return recipes;
    }

    private Map<Identifier, List<String>> loadItemTags() {
        final TagLoader<Holder<Item>> loader = new TagLoader<>(
            (id, _) -> BuiltInRegistries.ITEM.get(id),
            Registries.tagsDirPath(Registries.ITEM)
        );
        final Map<Identifier, List<TagLoader.EntryWithSource>> entries = new HashMap<>();
        addTagEntries(loader.load(dataResourceManager), entries);
        try (MultiPackResourceManager generated = createGeneratedResourceManager()) {
            addTagEntries(loader.load(generated), entries);
        }
        final Map<Identifier, List<String>> tags = new HashMap<>();
        loader.build(entries).forEach((id, holders) -> tags.put(id, holders.stream()
            .map(holder -> holder.unwrapKey().orElseThrow().identifier().toString())
            .toList()));
        return tags;
    }

    private static void addTagEntries(final Map<Identifier, List<TagLoader.EntryWithSource>> from,
                                      final Map<Identifier, List<TagLoader.EntryWithSource>> to) {
        from.forEach((id, entries) -> to.computeIfAbsent(id, _ -> new ArrayList<>()).addAll(entries));
    }

    private MultiPackResourceManager createGeneratedResourceManager() {
        final PackLocationInfo location = new PackLocationInfo(
            "generated",
            Component.empty(),
            PackSource.BUILT_IN,
            Optional.empty()
        );
        return new MultiPackResourceManager(
            PackType.SERVER_DATA,
            List.of(new PathPackResources(location, packOutput.getOutputFolder()))
        );
    }

    private Map<String, String> loadTranslations() {
        final Map<String, String> translations = new HashMap<>();
        for (final String namespace : assetsResourceManager.getNamespaces()) {
            final Identifier languageFile = Identifier.fromNamespaceAndPath(namespace, LANGUAGE_FILE);
            for (final Resource resource : assetsResourceManager.getResourceStack(languageFile)) {
                try (InputStream stream = resource.open()) {
                    Language.loadFromJson(stream, translations::put);
                } catch (final IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
        }
        return translations;
    }

    private static String resolveName(final String itemId, final Map<String, String> translations) {
        final Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(itemId));
        final Component name = item instanceof BlockItem blockItem
            && blockItem.getBlock().getDescriptionId().equals(item.getDescriptionId())
            ? blockItem.getBlock().getName()
            : item.getName(ItemStack.EMPTY);
        final Language previousLanguage = Language.getInstance();
        Language.inject(new TranslationsLanguage(translations));
        try {
            final String resolvedName = name.getString();
            return resolvedName.isEmpty()
                ? translations.getOrDefault(item.getDescriptionId(), itemId)
                : resolvedName;
        } finally {
            Language.inject(previousLanguage);
        }
    }

    private void write(final RecipeDocs docs) {
        try {
            Files.createDirectories(outputFile.getParent());
            Files.writeString(outputFile, GSON.toJson(docs) + "\n");
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public String getName() {
        return "Refined Storage recipes for the documentation";
    }

    private static final class Exporter {
        private final Map<Identifier, List<String>> itemTags;
        private final Set<String> referencedItems = new LinkedHashSet<>();

        private Exporter(final Map<Identifier, List<String>> itemTags) {
            this.itemTags = itemTags;
        }

        private RecipeDoc export(final String id, final RecipeDisplay display) {
            final String station = slot(display.craftingStation()).items().getFirst();
            return switch (display) {
                case ShapedCraftingRecipeDisplay shaped -> new RecipeDoc(
                    id, "shaped", station, shaped.width(), shaped.height(),
                    slots(shaped.ingredients()), slot(shaped.result()), null, null
                );
                case ShapelessCraftingRecipeDisplay shapeless -> new RecipeDoc(
                    id, "shapeless", station, null, null,
                    slots(shapeless.ingredients()), slot(shapeless.result()), null, null
                );
                case FurnaceRecipeDisplay cooking -> new RecipeDoc(
                    id, "cooking", station, null, null,
                    slots(List.of(cooking.ingredient())), slot(cooking.result()),
                    cooking.duration(), cooking.experience()
                );
                case StonecutterRecipeDisplay stonecutting -> new RecipeDoc(
                    id, "stonecutting", station, null, null,
                    slots(List.of(stonecutting.input())), slot(stonecutting.result()), null, null
                );
                case SmithingRecipeDisplay smithing -> new RecipeDoc(
                    id, "smithing", station, null, null,
                    slots(List.of(smithing.template(), smithing.base(), smithing.addition())),
                    slot(smithing.result()), null, null
                );
                default -> throw new IllegalStateException("Recipe " + id + " has an unsupported display " + display);
            };
        }

        private List<@Nullable SlotDoc> slots(final List<SlotDisplay> displays) {
            final List<@Nullable SlotDoc> slots = new ArrayList<>();
            for (final SlotDisplay display : displays) {
                slots.add(display instanceof SlotDisplay.Empty ? null : slot(display));
            }
            return slots;
        }

        private SlotDoc slot(final SlotDisplay display) {
            final SlotDoc slot = switch (display) {
                case SlotDisplay.ItemSlotDisplay item -> new SlotDoc(List.of(id(item.item())), null, null);
                case SlotDisplay.ItemStackSlotDisplay stack -> new SlotDoc(
                    List.of(id(stack.stack().item())),
                    null,
                    stack.stack().count() > 1 ? stack.stack().count() : null
                );
                case SlotDisplay.TagSlotDisplay tag -> new SlotDoc(
                    getTagItems(tag.tag().location()),
                    tag.tag().location().toString(),
                    null
                );
                case SlotDisplay.Composite composite -> new SlotDoc(
                    composite.contents().stream().flatMap(content -> slot(content).items().stream()).distinct()
                        .toList(),
                    null,
                    null
                );
                case SlotDisplay.WithRemainder withRemainder -> slot(withRemainder.input());
                case SlotDisplay.OnlyWithComponent onlyWithComponent -> slot(onlyWithComponent.source());
                default -> throw new IllegalStateException("Unsupported slot display " + display);
            };
            referencedItems.addAll(slot.items());
            return slot;
        }

        private List<String> getTagItems(final Identifier tag) {
            final List<String> items = itemTags.getOrDefault(tag, List.of()).stream()
                .filter(item -> DOCUMENTED_NAMESPACES.contains(Identifier.parse(item).getNamespace()))
                .toList();
            if (items.isEmpty()) {
                throw new IllegalStateException("Tag " + tag + " has no items");
            }
            return items;
        }

        private static String id(final Holder<Item> item) {
            return item.unwrapKey().orElseThrow().identifier().toString();
        }
    }

    private static final class TranslationsLanguage extends Language {
        private final Map<String, String> translations;

        private TranslationsLanguage(final Map<String, String> translations) {
            this.translations = translations;
        }

        @Override
        public String getOrDefault(final String elementId, final String defaultValue) {
            return translations.getOrDefault(elementId, defaultValue);
        }

        @Override
        public boolean has(final String elementId) {
            return translations.containsKey(elementId);
        }

        @Override
        public boolean isDefaultRightToLeft() {
            return false;
        }

        @Override
        public FormattedCharSequence getVisualOrder(final FormattedText logicalOrderText) {
            return sink -> logicalOrderText.visit(
                (style, text) -> StringDecomposer.iterateFormatted(text, style, sink)
                    ? Optional.empty()
                    : FormattedText.STOP_ITERATION,
                Style.EMPTY
            ).isPresent();
        }
    }

    private record RecipeDocs(Map<String, ItemDoc> items, List<RecipeDoc> recipes) {
    }

    private record ItemDoc(String name) {
    }

    private record RecipeDoc(String id,
                             String type,
                             String station,
                             @Nullable Integer width,
                             @Nullable Integer height,
                             List<@Nullable SlotDoc> ingredients,
                             SlotDoc result,
                             @Nullable Integer cookingTime,
                             @Nullable Float experience) {
    }

    private record SlotDoc(List<String> items, @Nullable String tag, @Nullable Integer count) {
    }
}
