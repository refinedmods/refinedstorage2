package com.refinedmods.refinedstorage.common.grid.filter;

import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;

import org.jspecify.annotations.Nullable;

public record GridFilter(String name, String query, @Nullable PlatformResourceKey icon) {
}
