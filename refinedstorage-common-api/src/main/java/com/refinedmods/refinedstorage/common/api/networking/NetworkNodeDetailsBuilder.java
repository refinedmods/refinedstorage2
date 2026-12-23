package com.refinedmods.refinedstorage.common.api.networking;

import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.resource.filter.FilterMode;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceContainer;

import java.util.List;
import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.apiguardian.api.API;
import org.jspecify.annotations.Nullable;

/**
 * Builds the details of a network node that are shown in the Network Monitor.
 * The elements are shown in the order in which they are added, below the energy usage and activeness of the node.
 * Use {@link com.refinedmods.refinedstorage.common.api.RefinedStorageApi#createNetworkNodeDetailsBuilder()}
 * to get an instance.
 */
@API(status = API.Status.STABLE, since = "3.3.0")
public interface NetworkNodeDetailsBuilder {
    /**
     * Adds text, which wraps when it doesn't fit.
     *
     * @param text the text
     * @return this builder
     */
    NetworkNodeDetailsBuilder text(Component text);

    /**
     * Adds a line of text with a right aligned part.
     *
     * @param text      the text
     * @param rightText the right aligned text
     * @return this builder
     */
    NetworkNodeDetailsBuilder text(Component text, Component rightText);

    /**
     * Adds a slot for each resource, an empty optional is an empty slot.
     *
     * @param resources the resources
     * @return this builder
     */
    NetworkNodeDetailsBuilder resources(List<Optional<ResourceKey>> resources);

    /**
     * Adds a slot for each resource, with its amount. An empty optional is an empty slot.
     *
     * @param resources the resources with their amount
     * @return this builder
     */
    NetworkNodeDetailsBuilder resourceAmounts(List<Optional<ResourceAmount>> resources);

    /**
     * Adds the stored amount and the capacity, with a progress bar.
     *
     * @param stored   the stored amount
     * @param capacity the capacity
     * @return this builder
     */
    NetworkNodeDetailsBuilder progress(long stored, long capacity);

    /**
     * Adds a title with a slot for each item.
     *
     * @param title the title
     * @param items the items, an empty stack is an empty slot
     * @return this builder
     */
    NetworkNodeDetailsBuilder items(Component title, List<ItemStack> items);

    /**
     * Adds a title with a slot for each pattern, which can be searched by output.
     *
     * @param title    the title
     * @param patterns the patterns, an empty stack is an empty slot
     * @return this builder
     */
    NetworkNodeDetailsBuilder patterns(Component title, List<ItemStack> patterns);

    /**
     * Adds the upgrades of the node.
     *
     * @param upgrades the upgrades, an empty stack is an empty slot
     * @return this builder
     */
    NetworkNodeDetailsBuilder upgrades(List<ItemStack> upgrades);

    /**
     * Adds the filter mode, the fuzzy mode and the filters.
     *
     * @param filterMode the filter mode, or {@code null} if the node always allows the filters
     * @param fuzzyMode  whether fuzzy mode is enabled
     * @param filters    the filters
     * @return this builder
     */
    NetworkNodeDetailsBuilder filters(@Nullable FilterMode filterMode, boolean fuzzyMode, ResourceContainer filters);

    /**
     * Adds a custom element. Its stream codec and renderer have to be registered.
     *
     * @param element the element
     * @return this builder
     * @see NetworkNodeDetailsElement
     */
    NetworkNodeDetailsBuilder element(NetworkNodeDetailsElement element);

    /**
     * Builds the details.
     *
     * @param details the details of the network node, which provide the energy usage and the activeness
     * @return the details with the added elements
     */
    NetworkNodeDetails build(NetworkNodeDetails details);
}
