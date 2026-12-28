package com.refinedmods.refinedstorage.common.support;

import java.util.List;
import java.util.function.Consumer;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public class CableAttachmentLootPoolEntry extends LootPoolSingletonContainer {
    public static final MapCodec<CableAttachmentLootPoolEntry> ENTRY_CODEC = RecordCodecBuilder.mapCodec(
        instance -> singletonFields(instance).apply(instance, CableAttachmentLootPoolEntry::new)
    );

    private CableAttachmentLootPoolEntry(final int weight,
                                         final int quality,
                                         final List<LootItemCondition> conditions,
                                         final List<LootItemFunction> functions) {
        super(weight, quality, conditions, functions);
    }

    public static Builder<?> builder() {
        return simpleBuilder(CableAttachmentLootPoolEntry::new);
    }

    @Override
    protected void createItemStack(final Consumer<ItemStack> output, final LootContext lootContext) {
        final BlockEntity blockEntity = lootContext.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (blockEntity instanceof AbstractCableLikeBlockEntity<?> cable) {
            cable.getAttachmentDrops().forEach(output);
        }
    }

    @Override
    public MapCodec<? extends LootPoolSingletonContainer> codec() {
        return ENTRY_CODEC;
    }
}
