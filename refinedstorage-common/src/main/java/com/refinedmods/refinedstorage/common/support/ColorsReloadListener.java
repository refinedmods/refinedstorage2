package com.refinedmods.refinedstorage.common.support;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.OptionalInt;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;

public class ColorsReloadListener extends SimplePreparableReloadListener<Map<String, Integer>> {
    public static final ResourceLocation ID = createIdentifier("colors");

    private static final Logger LOGGER = LoggerFactory.getLogger(ColorsReloadListener.class);
    private static final ResourceLocation COLORS = createIdentifier("colors.json");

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
            final OptionalInt color = parseColor(value);
            if (color.isEmpty()) {
                LOGGER.warn("Invalid color {} in {} from pack {}: expected #AARRGGBB, got {}", key, COLORS, packId,
                    value);
                return;
            }
            colors.put(key, color.getAsInt());
        });
    }

    private static OptionalInt parseColor(final JsonElement value) {
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            return OptionalInt.empty();
        }
        final String text = value.getAsString();
        if (text.length() != 9 || text.charAt(0) != '#') {
            return OptionalInt.empty();
        }
        try {
            return OptionalInt.of(HexFormat.fromHexDigits(text, 1, text.length()));
        } catch (final IllegalArgumentException e) {
            return OptionalInt.empty();
        }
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
