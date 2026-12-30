package com.refinedmods.refinedstorage.neoforge.datagen;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.neoforged.neoforge.common.ModConfigSpec;

class VariablesDocsProvider implements DataProvider {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final ModConfigSpec configSpec;
    private final Path outputFile;

    VariablesDocsProvider(final ModConfigSpec configSpec, final Path outputFile) {
        this.configSpec = configSpec;
        this.outputFile = outputFile;
    }

    @Override
    public CompletableFuture<?> run(final CachedOutput cache) {
        final Map<String, Object> variables = new TreeMap<>();
        variables.put("config", getDefaults(configSpec.getSpec()));
        try {
            Files.createDirectories(outputFile.getParent());
            Files.writeString(outputFile, GSON.toJson(variables) + "\n");
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
        return CompletableFuture.completedFuture(null);
    }

    private static Map<String, Object> getDefaults(final UnmodifiableConfig config) {
        final Map<String, Object> defaults = new TreeMap<>();
        config.valueMap().forEach((key, value) -> {
            switch (value) {
                case UnmodifiableConfig nested -> defaults.put(key, getDefaults(nested));
                case ModConfigSpec.ValueSpec valueSpec -> defaults.put(key, toJsonValue(valueSpec.getDefault()));
                default -> throw new IllegalStateException("Unsupported config entry " + key + ": " + value);
            }
        });
        return defaults;
    }

    private static Object toJsonValue(final Object value) {
        return value instanceof Enum<?> enumValue ? enumValue.name() : value;
    }

    @Override
    public String getName() {
        return "Refined Storage variables for the documentation";
    }
}
