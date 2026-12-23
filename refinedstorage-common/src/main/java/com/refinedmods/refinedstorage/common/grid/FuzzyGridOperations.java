package com.refinedmods.refinedstorage.common.grid;

import com.refinedmods.refinedstorage.api.network.node.grid.GridExtractMode;
import com.refinedmods.refinedstorage.api.network.node.grid.GridInsertMode;
import com.refinedmods.refinedstorage.api.network.node.grid.GridOperations;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.ExtractableStorage;
import com.refinedmods.refinedstorage.api.storage.InsertableStorage;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.storage.root.FuzzyRootStorage;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;
import com.refinedmods.refinedstorage.common.support.resource.FluidResource;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
import com.refinedmods.refinedstorage.common.support.resource.ResourceCodecs;

import java.net.URI;

import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;

// Works around mods whose data components don't implement equals/hashCode properly (GH-1104).
// The Grid sends a resource to the client, and the client sends it back when the player clicks it.
// For such mods, the resource the server decodes from that request no longer equals the key the
// network stores it under, so the exact extraction fails even though the item is right there.
// In that case we fall back to the variants of the same item (ignoring components) and pick the
// one the player actually clicked.
//
// The fallback must only run for that reason, never just because an exact extraction failed.
// Otherwise the player gets a different variant than the one they clicked:
// - GH-1456: the clicked resource is in the network but can't be extracted (e.g. it sits behind
//   an External Storage set to "Insert only"). See isUnknownToNetwork.
// - GH-1433: the clicked resource was in the network but is already gone, e.g. a quick second
//   Shift-click whose request arrives before the client got the Grid update. See
//   isSameResourceWhenEncoded.
public class FuzzyGridOperations implements GridOperations {
    private static final Logger LOGGER = LoggerFactory.getLogger(FuzzyGridOperations.class);

    private static final Component INACCURATE_EXTRACTION = createTranslation("gui", "grid.inaccurate_extraction");
    private static final Component CHECK_CHAT_FOR_MORE_DETAILS =
        createTranslation("gui", "grid.inaccurate_extraction.check_chat_for_more_details");
    private static final Component READ_MORE = createTranslation("gui", "grid.inaccurate_extraction.read_more")
        .setStyle(Style.EMPTY
            .withClickEvent(new ClickEvent.OpenUrl(
                URI.create("https://refinedmods.com/refined-storage/troubleshooting/inaccurate-extraction.html")))
            .withColor(ChatFormatting.BLUE)
            .withUnderlined(true));

    private final ServerPlayer player;
    private final FuzzyRootStorage fuzzyRootStorage;
    private final GridOperations delegate;

    public FuzzyGridOperations(final ServerPlayer player,
                               final FuzzyRootStorage fuzzyRootStorage,
                               final GridOperations delegate) {
        this.player = player;
        this.fuzzyRootStorage = fuzzyRootStorage;
        this.delegate = delegate;
    }

    @Override
    public boolean extract(final ResourceKey resource,
                           final GridExtractMode extractMode,
                           final InsertableStorage destination) {
        final boolean success = delegate.extract(resource, extractMode, destination);
        if (!success) {
            LOGGER.warn("Failed to extract resource in Grid: {}", resource);
            if (resource instanceof ItemResource itemResource) {
                itemResource.components().entrySet().forEach(e -> {
                    final DataComponentType<?> componentType = e.getKey();
                    final Identifier key = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(componentType);
                    LOGGER.warn("Component {} = {}", key, e.getValue());
                });
            }
        }
        if (!success
            && isUnknownToNetwork(resource)
            && tryFuzzyExtractBecauseModHasUnstableDataComponentEquality(resource, extractMode, destination)) {
            return true;
        }
        return success;
    }

    // GH-1456: if the network knows the exact resource, its equality evidently works and the
    // extraction failed for a legitimate reason (e.g. an "Insert only" External Storage). Falling
    // back would extract another variant, so don't.
    // This alone isn't enough (GH-1433): when the player clicks quickly, several extraction
    // packets can arrive before the client receives the Grid update. The first one extracts the
    // last of the resource, so for the next ones its count is 0 as well.
    // It does make for a cheap early exit before isSameResourceWhenEncoded.
    private boolean isUnknownToNetwork(final ResourceKey resource) {
        return fuzzyRootStorage.get(resource) == 0;
    }

    private boolean tryFuzzyExtractBecauseModHasUnstableDataComponentEquality(final ResourceKey resource,
                                                                              final GridExtractMode extractMode,
                                                                              final InsertableStorage destination) {
        for (final ResourceKey fuzzyResource : fuzzyRootStorage.getFuzzy(resource)) {
            if (isSameResourceWhenEncoded(resource, fuzzyResource)
                && delegate.extract(fuzzyResource, extractMode, destination)) {
                final String modId = getModId(resource);
                final Component baseMessage = createTranslation(
                    "gui",
                    "grid.inaccurate_extraction.due_to_bug_in_other_mod_wrong_resource_maybe_extracted",
                    modId
                ).append(" ");
                RefinedStorageApi.INSTANCE.sendMessage(player, INACCURATE_EXTRACTION,
                    baseMessage.copy().append(CHECK_CHAT_FOR_MORE_DETAILS));
                player.sendSystemMessage(baseMessage.copy().append(READ_MORE));
                return true;
            }
        }
        return false;
    }

    // GH-1433: only fall back to a variant that is the same item as the one the player clicked.
    // We can't ask equals/hashCode (those are what's broken), so compare what the resources look
    // like on the wire instead, using the same codec the Grid uses to sync resources. A buggy
    // component still encodes to the same bytes, so the clicked variant matches.
    // If the clicked resource is simply gone (a stale request), no variant matches and nothing
    // is extracted. Before this, the first variant of the same item was extracted, which also
    // meant that with a buggy mod you got an arbitrary variant, not the one you clicked.
    // Limitation: a mod whose encoding isn't deterministic (e.g. a hash-ordered map) won't match
    // either, and can't be extracted through this fallback. That's better than a wrong item.
    private boolean isSameResourceWhenEncoded(final ResourceKey resource, final ResourceKey candidate) {
        if (!(resource instanceof PlatformResourceKey platformResource)
            || !(candidate instanceof PlatformResourceKey platformCandidate)) {
            return false;
        }
        final RegistryFriendlyByteBuf resourceBuf = encode(platformResource);
        final RegistryFriendlyByteBuf candidateBuf = encode(platformCandidate);
        try {
            return ByteBufUtil.equals(resourceBuf, candidateBuf);
        } finally {
            resourceBuf.release();
            candidateBuf.release();
        }
    }

    @SuppressWarnings("deprecation")
    private RegistryFriendlyByteBuf encode(final PlatformResourceKey resource) {
        final RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), player.registryAccess());
        ResourceCodecs.STREAM_CODEC.encode(buf, resource);
        return buf;
    }

    private static String getModId(final ResourceKey resource) {
        if (resource instanceof ItemResource itemResource) {
            return BuiltInRegistries.ITEM.getKey(itemResource.item()).getNamespace();
        } else if (resource instanceof FluidResource fluidResource) {
            return BuiltInRegistries.FLUID.getKey(fluidResource.fluid()).getNamespace();
        }
        return "<unknown>";
    }

    @Override
    public boolean insert(final ResourceKey resource, final GridInsertMode insertMode,
                          final ExtractableStorage source) {
        return delegate.insert(resource, insertMode, source);
    }
}
