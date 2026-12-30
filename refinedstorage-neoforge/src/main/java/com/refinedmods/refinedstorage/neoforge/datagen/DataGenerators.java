package com.refinedmods.refinedstorage.neoforge.datagen;

import com.refinedmods.refinedstorage.neoforge.ConfigImpl;
import com.refinedmods.refinedstorage.neoforge.datagen.loot.LootTableProviderImpl;
import com.refinedmods.refinedstorage.neoforge.datagen.model.ModelProviders;
import com.refinedmods.refinedstorage.neoforge.datagen.recipe.MainRecipeProvider;
import com.refinedmods.refinedstorage.neoforge.datagen.recipe.RecipeDocsProvider;
import com.refinedmods.refinedstorage.neoforge.datagen.recipe.RecoloringRecipeProvider;
import com.refinedmods.refinedstorage.neoforge.datagen.tag.BlockTagsProvider;
import com.refinedmods.refinedstorage.neoforge.datagen.tag.ItemTagsProvider;

import java.nio.file.Path;
import java.util.List;

import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.data.advancements.AdvancementProvider;
import net.minecraft.server.packs.PackType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.MOD_ID;

@EventBusSubscriber(modid = MOD_ID)
public class DataGenerators {
    private DataGenerators() {
    }

    @SubscribeEvent
    public static void onGatherData(final GatherDataEvent.Client e) {
        final DataGenerator generator = e.getGenerator();
        final DataGenerator.PackGenerator pack = generator.getVanillaPack(true);
        pack.addProvider(ModelProviders::new);
        pack.addProvider(output -> new LootTableProviderImpl(output, e.getLookupProvider()));
        pack.addProvider(output -> new RecoloringRecipeProvider.Runner(output, e.getLookupProvider()));
        pack.addProvider(output -> new MainRecipeProvider.Runner(output, e.getLookupProvider()));
        final BlockTagsProvider blockTagsProvider = pack.addProvider(output ->
            new BlockTagsProvider(output, e.getLookupProvider()));
        pack.addProvider(output ->
            new ItemTagsProvider(output, e.getLookupProvider(), blockTagsProvider.contentsGetter()));
        pack.addProvider(output -> new AdvancementProvider(
            output,
            e.getLookupProvider(),
            List.of(new com.refinedmods.refinedstorage.neoforge.datagen.advancement.AdvancementProvider())
        ));
        pack.addProvider(output -> new RecipeDocsProvider(
            output,
            e.getLookupProvider(),
            e.getResourceManager(PackType.SERVER_DATA),
            e.getResourceManager(PackType.CLIENT_RESOURCES),
            getDocsPath(output).resolve("recipes.json")
        ));
        pack.addProvider(output -> new VariablesDocsProvider(
            new ConfigImpl().getSpec(),
            getDocsPath(output).resolve("variables.json")
        ));
    }

    private static Path getDocsPath(final PackOutput output) {
        final Path generatedResources = output.getOutputFolder().toAbsolutePath().normalize();
        final Path repositoryRoot = generatedResources.getParent().getParent().getParent().getParent();
        return repositoryRoot.resolve("docs");
    }
}
