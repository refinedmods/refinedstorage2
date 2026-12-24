package com.refinedmods.refinedstorage.common.support;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;

public class ColorsReloadListener extends SimplePreparableReloadListener<Map<String, Integer>> {
    public static final Identifier ID = createIdentifier("colors");

    private static final Logger LOGGER = LoggerFactory.getLogger(ColorsReloadListener.class);
    private static final Identifier COLORS = createIdentifier("colors.json");

    @Override
    protected Map<String, Integer> prepare(final ResourceManager resourceManager, final ProfilerFiller profiler) {
        final Map<String, Integer> colors = new HashMap<>();
        for (final Resource resource : resourceManager.getResourceStack(COLORS)) {
            try (Reader reader = resource.openAsReader()) {
                readColors(JsonParser.parseReader(reader), resource.sourcePackId(), colors);
            } catch (final IOException | JsonParseException e) {
                LOGGER.warn("Could not read {} from pack {}", COLORS, resource.sourcePackId(), e);
            }
        }
        return colors;
    }

    private static void readColors(final JsonElement json, final String packId, final Map<String, Integer> colors) {
        if (!json.isJsonObject()) {
            LOGGER.warn("{} from pack {} is not a JSON object", COLORS, packId);
            return;
        }
        json.getAsJsonObject().asMap().forEach((key, value) -> {
            if (!Colors.SETTERS.containsKey(key)) {
                LOGGER.warn("Unknown color {} in {} from pack {}", key, COLORS, packId);
                return;
            }
            ExtraCodecs.STRING_ARGB_COLOR.parse(JsonOps.INSTANCE, value)
                .ifSuccess(color -> colors.put(key, color))
                .ifError(error -> LOGGER.warn("Invalid color {} in {} from pack {}: {}", key, COLORS, packId,
                    error.message()));
        });
    }

    @Override
    protected void apply(final Map<String, Integer> colors,
                         final ResourceManager resourceManager,
                         final ProfilerFiller profiler) {
        Colors.SETTERS.forEach((key, setter) -> {
            final Integer color = colors.get(key);
            if (color == null) {
                LOGGER.error("Missing color {} in {}", key, COLORS);
                return;
            }
            setter.accept(color);
        });
    }
}
