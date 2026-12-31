package com.refinedmods.refinedstorage.common.grid.filter;

import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.support.ErrorHandlingListCodec;
import com.refinedmods.refinedstorage.common.support.resource.ResourceCodecs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.FileUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FileGridFilterRepository implements GridFilterRepository {
    private static final Logger LOGGER = LoggerFactory.getLogger(FileGridFilterRepository.class);
    private static final Codec<GridFilter> FILTER_CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("name").forGetter(GridFilter::name),
        Codec.STRING.fieldOf("query").forGetter(GridFilter::query),
        ResourceCodecs.CODEC.optionalFieldOf("icon").forGetter(filter -> Optional.ofNullable(filter.icon()))
    ).apply(instance, (name, query, icon) -> new GridFilter(name, query, icon.orElse(null))));
    private static final Codec<List<GridFilter>> CODEC = new ErrorHandlingListCodec<>(
        FILTER_CODEC,
        "Failed to deserialize saved grid filter: "
    );
    private static final String FILTERS_TAG = "filters";
    private static final String ACTIVE_TAG = "active";

    private final Path path;

    private FileGridFilterRepository(final Path path) {
        this.path = path;
    }

    public static GridFilterRepository create() {
        return new FileGridFilterRepository(
            Platform.INSTANCE.getGameDirectory().resolve("refinedstorage_grid_filters.dat")
        );
    }

    @Override
    public void save(final GridFilters filters) {
        try {
            FileUtil.createDirectoriesSafe(path.getParent());
        } catch (IOException e) {
            LOGGER.error("Failed to create directories for saved grid filters", e);
            return;
        }
        CODEC.encodeStart(NbtOps.INSTANCE, filters.filters()).ifSuccess(tag -> {
            try {
                final CompoundTag rootTag = new CompoundTag();
                rootTag.put(FILTERS_TAG, tag);
                rootTag.putInt(ACTIVE_TAG, filters.activeIndex());
                NbtIo.writeCompressed(rootTag, path);
            } catch (IOException e) {
                LOGGER.error("Failed to save grid filters", e);
            }
        }).ifError(error -> LOGGER.error("Failed to serialize grid filters: {}", error.message()));
    }

    @Override
    public GridFilters load() {
        if (!Files.exists(path)) {
            return GridFilters.EMPTY;
        }
        try {
            final CompoundTag rootTag = NbtIo.readCompressed(path, NbtAccounter.unlimitedHeap());
            final int activeIndex = rootTag.getIntOr(ACTIVE_TAG, GridFilters.NONE_ACTIVE);
            return CODEC.parse(NbtOps.INSTANCE, rootTag.get(FILTERS_TAG))
                .map(filters -> new GridFilters(filters, activeIndex))
                .resultOrPartial(error -> LOGGER.warn("Failed to load grid filters: {}", error))
                .orElse(GridFilters.EMPTY);
        } catch (IOException e) {
            LOGGER.error("Failed to load grid filters", e);
            return GridFilters.EMPTY;
        }
    }
}
