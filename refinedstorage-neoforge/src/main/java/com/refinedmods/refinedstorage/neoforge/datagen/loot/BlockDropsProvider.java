package com.refinedmods.refinedstorage.neoforge.datagen.loot;

import com.refinedmods.refinedstorage.common.content.Blocks;
import com.refinedmods.refinedstorage.common.storage.FluidStorageVariant;
import com.refinedmods.refinedstorage.common.storage.ItemStorageVariant;
import com.refinedmods.refinedstorage.common.storage.portablegrid.PortableGridLootItemFunction;
import com.refinedmods.refinedstorage.common.storage.storageblock.StorageBlockLootItemFunction;
import com.refinedmods.refinedstorage.common.support.CableAttachmentLootPoolEntry;
import com.refinedmods.refinedstorage.common.support.energy.EnergyLootItemFunction;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public class BlockDropsProvider extends BlockLootSubProvider {
    public BlockDropsProvider(final HolderLookup.Provider provider) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), provider);
    }

    @Override
    protected void generate() {
        Blocks.INSTANCE.getCable().forEach((_, _, block) -> dropCable(block.get()));
        Blocks.INSTANCE.getGrid().forEach((_, _, block) -> drop(block.get()));
        Blocks.INSTANCE.getCraftingGrid().forEach((_, _, block) -> drop(block.get()));
        Blocks.INSTANCE.getPatternGrid().forEach((_, _, block) -> drop(block.get()));
        Blocks.INSTANCE.getController().forEach((_, _, block) -> add(block.get(),
            createSingleItemTable(block.get())
                .apply(EnergyLootItemFunction::new)
                .apply(copyName())
        ));
        add(Blocks.INSTANCE.getPortableGrid(), createSingleItemTable(Blocks.INSTANCE.getPortableGrid())
            .apply(copyName())
            .apply(PortableGridLootItemFunction::new));
        add(Blocks.INSTANCE.getCreativePortableGrid(), createSingleItemTable(Blocks.INSTANCE.getCreativePortableGrid())
            .apply(copyName())
            .apply(PortableGridLootItemFunction::new));
        Blocks.INSTANCE.getCreativeController().forEach((_, _, block) -> drop(block.get()));
        Blocks.INSTANCE.getDetector().forEach((_, _, block) -> drop(block.get()));
        Blocks.INSTANCE.getConstructor().forEach((_, _, block) -> dropCable(block.get()));
        Blocks.INSTANCE.getDestructor().forEach((_, _, block) -> dropCable(block.get()));
        Blocks.INSTANCE.getExternalStorage().forEach((_, _, block) -> dropCable(block.get()));
        Blocks.INSTANCE.getImporter().forEach((_, _, block) -> dropCable(block.get()));
        Blocks.INSTANCE.getExporter().forEach((_, _, block) -> dropCable(block.get()));
        Blocks.INSTANCE.getWirelessTransmitter().forEach((_, _, block) -> drop(block.get()));
        Blocks.INSTANCE.getNetworkReceiver().forEach((_, _, block) -> drop(block.get()));
        Blocks.INSTANCE.getNetworkTransmitter().forEach((_, _, block) -> drop(block.get()));
        Blocks.INSTANCE.getSecurityManager().forEach((_, _, block) -> drop(block.get()));
        Blocks.INSTANCE.getRelay().forEach((_, _, block) -> drop(block.get()));
        Blocks.INSTANCE.getDiskInterface().forEach((_, _, block) -> drop(block.get()));
        Blocks.INSTANCE.getAutocrafter().forEach((_, _, block) -> drop(block.get()));
        Blocks.INSTANCE.getAutocrafterManager().forEach((_, _, block) -> drop(block.get()));
        Blocks.INSTANCE.getAutocraftingMonitor().forEach((_, _, block) -> drop(block.get()));
        Blocks.INSTANCE.getNetworkMonitor().forEach((_, _, block) -> drop(block.get()));
        drop(Blocks.INSTANCE.getInterface());
        drop(Blocks.INSTANCE.getDiskDrive());
        drop(Blocks.INSTANCE.getStorageMonitor());
        add(Blocks.INSTANCE.getMachineCasing(), createSingleItemTable(Blocks.INSTANCE.getMachineCasing()));
        for (final ItemStorageVariant variant : ItemStorageVariant.values()) {
            dropStorageBlock(Blocks.INSTANCE.getItemStorageBlock(variant));
        }
        for (final FluidStorageVariant variant : FluidStorageVariant.values()) {
            dropStorageBlock(Blocks.INSTANCE.getFluidStorageBlock(variant));
        }
    }

    private void drop(final Block block) {
        add(block, createSingleItemTable(block)
            .apply(copyName()));
    }

    private void dropCable(final Block block) {
        add(block, LootTable.lootTable()
            .withPool(applyExplosionCondition(block, LootPool.lootPool()
                .add(LootItem.lootTableItem(block).apply(copyName()))))
            .withPool(applyExplosionCondition(block, LootPool.lootPool()
                .add(CableAttachmentLootPoolEntry.builder()))));
    }

    private void dropStorageBlock(final Block block) {
        add(block, createSingleItemTable(block)
            .apply(StorageBlockLootItemFunction::new)
            .apply(copyName()));
    }

    private static CopyComponentsFunction.Builder copyName() {
        return CopyComponentsFunction.copyComponentsFromBlockEntity(LootContextParams.BLOCK_ENTITY)
            .include(DataComponents.CUSTOM_NAME);
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        final List<Block> blocks = new ArrayList<>();
        blocks.addAll(Blocks.INSTANCE.getCable().values());
        blocks.addAll(Blocks.INSTANCE.getGrid().values());
        blocks.addAll(Blocks.INSTANCE.getCraftingGrid().values());
        blocks.addAll(Blocks.INSTANCE.getPatternGrid().values());
        blocks.addAll(Blocks.INSTANCE.getController().values());
        blocks.addAll(Blocks.INSTANCE.getCreativeController().values());
        blocks.addAll(Blocks.INSTANCE.getDetector().values());
        blocks.addAll(Blocks.INSTANCE.getExternalStorage().values());
        blocks.addAll(Blocks.INSTANCE.getConstructor().values());
        blocks.addAll(Blocks.INSTANCE.getDestructor().values());
        blocks.addAll(Blocks.INSTANCE.getImporter().values());
        blocks.addAll(Blocks.INSTANCE.getExporter().values());
        blocks.addAll(Blocks.INSTANCE.getWirelessTransmitter().values());
        blocks.addAll(Blocks.INSTANCE.getNetworkReceiver().values());
        blocks.addAll(Blocks.INSTANCE.getNetworkTransmitter().values());
        blocks.addAll(Blocks.INSTANCE.getSecurityManager().values());
        blocks.addAll(Blocks.INSTANCE.getRelay().values());
        blocks.addAll(Blocks.INSTANCE.getDiskInterface().values());
        blocks.addAll(Blocks.INSTANCE.getAutocrafter().values());
        blocks.addAll(Blocks.INSTANCE.getAutocrafterManager().values());
        blocks.addAll(Blocks.INSTANCE.getAutocraftingMonitor().values());
        blocks.addAll(Blocks.INSTANCE.getNetworkMonitor().values());
        blocks.add(Blocks.INSTANCE.getInterface());
        blocks.add(Blocks.INSTANCE.getDiskDrive());
        blocks.add(Blocks.INSTANCE.getStorageMonitor());
        blocks.add(Blocks.INSTANCE.getMachineCasing());
        blocks.add(Blocks.INSTANCE.getPortableGrid());
        blocks.add(Blocks.INSTANCE.getCreativePortableGrid());
        for (final ItemStorageVariant variant : ItemStorageVariant.values()) {
            blocks.add(Blocks.INSTANCE.getItemStorageBlock(variant));
        }
        for (final FluidStorageVariant variant : FluidStorageVariant.values()) {
            blocks.add(Blocks.INSTANCE.getFluidStorageBlock(variant));
        }
        return blocks;
    }
}
