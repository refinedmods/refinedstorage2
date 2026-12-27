package com.refinedmods.refinedstorage.fabric.mixin;

import com.refinedmods.refinedstorage.common.support.AbstractCableLikeBlockEntity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(StructureTemplate.class)
public abstract class AbstractStructureTemplateMixin {
    @WrapOperation(
        method = "placeInWorld",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/BlockEntity;loadWithComponents("
                + "Lnet/minecraft/world/level/storage/ValueInput;)V"
        )
    )
    private void transformCable(final BlockEntity blockEntity,
                                final ValueInput input,
                                final Operation<Void> original,
                                @Local(argsOnly = true) final StructurePlaceSettings settings) {
        original.call(blockEntity, input);
        if (blockEntity instanceof AbstractCableLikeBlockEntity<?> cable) {
            cable.transform(settings.getMirror(), settings.getRotation());
        }
    }
}
