package com.refinedmods.refinedstorage.common.grid.view;

import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.common.api.grid.GridResourceAttributeKeys;
import com.refinedmods.refinedstorage.common.api.grid.view.GridResource;
import com.refinedmods.refinedstorage.common.api.grid.view.GridResourceAttributeKey;
import com.refinedmods.refinedstorage.common.api.grid.view.GridResourceType;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
import com.refinedmods.refinedstorage.common.util.ClientPlatformUtil;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.google.common.base.Supplier;
import com.google.common.base.Suppliers;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;

public abstract class AbstractItemGridResourceType implements GridResourceType {
    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractItemGridResourceType.class);
    private static final Identifier SPRITE = createIdentifier("widget/side_button/grid/resource_type/item");
    private static final MutableComponent TITLE = createTranslation("gui", "grid.resource_type.item");

    @Override
    public MapCodec<GridResource> getMapCodec() {
        return GridResourceCodecs.ITEM;
    }

    @Override
    public GridResource apply(final ResourceKey resource) {
        final ItemResource itemResource = (ItemResource) resource;
        final Item item = itemResource.item();
        final ItemStack itemStack = itemResource.toItemStack();
        final String originalName = item.getName(itemStack).getString();
        final String customName = itemStack.getHoverName().getString();
        final String modId = getModId(itemStack);
        final String modName = getModName(modId).orElse("");
        final Map<GridResourceAttributeKey, Supplier<Set<String>>> attributes = Map.of(
            GridResourceAttributeKeys.MOD_ID, Suppliers.ofInstance(Set.of(modId)),
            GridResourceAttributeKeys.MOD_NAME, Suppliers.ofInstance(Set.of(modName)),
            GridResourceAttributeKeys.TAGS, Suppliers.memoize(() -> getTags(item)),
            GridResourceAttributeKeys.TOOLTIP, Suppliers.memoize(() -> Set.of(getTooltip(itemStack))),
            GridResourceAttributeKeys.PROPERTIES, Suppliers.memoize(() -> ItemGridResourceProperties.of(itemStack))
        );
        return new ItemGridResource(
            itemResource,
            itemStack,
            customName,
            originalName,
            k -> attributes.getOrDefault(k, Collections::emptySet).get()
        );
    }

    @Override
    public Class<? extends ResourceKey> getResourceType() {
        return ItemResource.class;
    }

    private String getTooltip(final ItemStack itemStack) {
        try {
            return itemStack
                .getTooltipLines(Item.TooltipContext.of(ClientPlatformUtil.getClientLevel()),
                    ClientPlatformUtil.getClientPlayer(), TooltipFlag.ADVANCED)
                .stream()
                .map(Component::getString)
                .collect(Collectors.joining("\n"));
        } catch (final Throwable t) {
            LOGGER.warn("Failed to get tooltip for item {}", itemStack, t);
            return "";
        }
    }

    private Set<String> getTags(final Item item) {
        final Stream<String> itemTags = BuiltInRegistries.ITEM.getResourceKey(item)
            .flatMap(BuiltInRegistries.ITEM::get)
            .stream()
            .flatMap(Holder::tags)
            .map(tagKey -> tagKey.location().getPath());

        if (item instanceof BlockItem blockItem) {
            final Stream<String> blockTags = BuiltInRegistries.BLOCK.getResourceKey(blockItem.getBlock())
                .flatMap(BuiltInRegistries.BLOCK::get)
                .stream()
                .flatMap(Holder::tags)
                .map(tagKey -> tagKey.location().getPath());

            return Stream.concat(itemTags, blockTags).collect(Collectors.toSet());
        } else {
            return itemTags.collect(Collectors.toSet());
        }
    }

    @Override
    public MutableComponent getTitle() {
        return TITLE;
    }

    @Override
    public Identifier getSprite() {
        return SPRITE;
    }

    public abstract String getModId(ItemStack itemStack);

    public abstract Optional<String> getModName(String modId);
}
