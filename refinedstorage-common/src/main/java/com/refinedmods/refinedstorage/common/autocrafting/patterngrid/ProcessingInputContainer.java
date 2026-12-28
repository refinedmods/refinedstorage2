package com.refinedmods.refinedstorage.common.autocrafting.patterngrid;

import com.refinedmods.refinedstorage.common.api.support.resource.ResourceContainer;

import java.util.Set;

import net.minecraft.resources.Identifier;

public interface ProcessingInputContainer extends ResourceContainer {
    Set<Identifier> getAllowedTagIds(int index);

    void setAllowedTagIds(int index, Set<Identifier> ids);
}
