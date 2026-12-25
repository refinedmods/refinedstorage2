package com.refinedmods.refinedstorage.common.support.network;

import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.support.network.InWorldNetworkNodeContainer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

// Rescans networks from the places where an earlier scan was stopped by a chunk that wasn't FULL, once that chunk
// is FULL. See GH-1470.
//
// Why this is necessary:
// - A network scan (ConnectionProviderImpl) only looks into chunks that are FULL, as looking into any other chunk
//   would make the server wait for it, or even hang (GH-1420). A neighbor in a chunk that isn't FULL is treated as
//   absent, so the scan stops at that chunk border.
// - Usually that's fine: when the chunk becomes FULL for the first time, its block entities are added to the level
//   (BlockEntity#clearRemoved), set up their network nodes and connect back across the border.
// - But when a player moves away, a chunk is first only "demoted": it stops being FULL, while its block entities stay
//   in memory and in their network. It's only unloaded (BlockEntity#setRemoved) about 10 chunks further out. When a
//   demoted chunk becomes FULL again, its block entities are NOT set up again, so nothing connects back.
// - If a scan was stopped at the border of such a chunk in the meantime (a node being set up next to it, or a node
//   being removed and the network split), the network stays split in two, even though the cables touch and every
//   chunk is loaded again. The part without a controller is then disabled until some block in the network changes.
//
// For example, with a network that has a part A (with the controller) and a part B, in neighboring chunks:
// 1. A player goes to A. A becomes FULL, B not yet.
// 2. The player goes past B. A is demoted: it's no longer FULL, but not unloaded either (setRemoved isn't called).
//    B becomes FULL and is set up, but its scan doesn't reach A, because A's chunk isn't FULL.
// 3. The player goes to the middle. A becomes FULL again, but nothing is triggered, so A and B stay separate
//    networks. B has no controller, so its devices are disabled.
//
// The fix: every scan that is stopped by a chunk that isn't FULL records that chunk, together with the container it
// was scanning from. Every server tick, the recorded chunks are checked. Once a chunk is FULL, the network is
// rescanned from the recorded containers, which walks across the border again and merges the networks.
// Vanilla has no event for a chunk becoming FULL again that works the same on every platform, which is why this
// polls. That's cheap: it only checks the few chunks where a scan was actually stopped.
public final class NetworkRescans {
    private static final Map<BlockedChunk, Set<InWorldNetworkNodeContainer>> BLOCKED_CONTAINERS = new HashMap<>();

    private NetworkRescans() {
    }

    static boolean isChunkFull(final Level level, final BlockPos pos) {
        return level.getChunkSource().getChunkNow(
            SectionPos.blockToSectionCoord(pos.getX()),
            SectionPos.blockToSectionCoord(pos.getZ())
        ) != null;
    }

    static void blocked(final GlobalPos pos, final InWorldNetworkNodeContainer from) {
        final BlockedChunk chunk = new BlockedChunk(
            pos.dimension(),
            SectionPos.blockToSectionCoord(pos.pos().getX()),
            SectionPos.blockToSectionCoord(pos.pos().getZ())
        );
        BLOCKED_CONTAINERS.computeIfAbsent(chunk, key -> new HashSet<>()).add(from);
    }

    public static void tick(final MinecraftServer server) {
        final Set<InWorldNetworkNodeContainer> toRescan = pollRescannable(server);
        if (toRescan.isEmpty()) {
            return;
        }
        // A rescan walks the whole network, and so also crosses every other recorded border of that network whose
        // chunk is FULL by now. One rescan per network per tick is enough.
        final Set<Network> rescannedNetworks = new HashSet<>();
        for (final InWorldNetworkNodeContainer container : toRescan) {
            final Network network = container.getNode().getNetwork();
            if (network == null || rescannedNetworks.contains(network)) {
                continue;
            }
            final ServerLevel level = server.getLevel(container.getPosition().dimension());
            RefinedStorageApi.INSTANCE.updateNetworkNodeContainer(container, level);
            final Network networkAfterRescan = container.getNode().getNetwork();
            if (networkAfterRescan != null) {
                rescannedNetworks.add(networkAfterRescan);
            }
        }
    }

    public static void clear() {
        BLOCKED_CONTAINERS.clear();
    }

    private static Set<InWorldNetworkNodeContainer> pollRescannable(final MinecraftServer server) {
        final Set<InWorldNetworkNodeContainer> toRescan = new LinkedHashSet<>();
        final Iterator<Map.Entry<BlockedChunk, Set<InWorldNetworkNodeContainer>>> it =
            BLOCKED_CONTAINERS.entrySet().iterator();
        while (it.hasNext()) {
            final Map.Entry<BlockedChunk, Set<InWorldNetworkNodeContainer>> entry = it.next();
            final Set<InWorldNetworkNodeContainer> containers = entry.getValue();
            // Containers are removed when their own chunk unloads or their block is broken. Dropping them here keeps
            // this from growing forever for chunks that never become FULL again.
            containers.removeIf(InWorldNetworkNodeContainer::isRemoved);
            if (!containers.isEmpty() && entry.getKey().isFull(server)) {
                pollRescannable(server, containers, toRescan);
            }
            if (containers.isEmpty()) {
                it.remove();
            }
        }
        return toRescan;
    }

    private static void pollRescannable(final MinecraftServer server,
                                        final Set<InWorldNetworkNodeContainer> containers,
                                        final Set<InWorldNetworkNodeContainer> toRescan) {
        final Iterator<InWorldNetworkNodeContainer> it = containers.iterator();
        while (it.hasNext()) {
            final InWorldNetworkNodeContainer container = it.next();
            if (canRescan(server, container)) {
                toRescan.add(container);
                it.remove();
            }
        }
    }

    private static boolean canRescan(final MinecraftServer server, final InWorldNetworkNodeContainer container) {
        if (container.getNode().getNetwork() == null) {
            return false;
        }
        // The container's own chunk must be FULL as well. Otherwise the rescan couldn't even see the container's
        // direct neighbors, and would split it off from the rest of its network. It stays recorded until then.
        final GlobalPos pos = container.getPosition();
        final ServerLevel level = server.getLevel(pos.dimension());
        return level != null && isChunkFull(level, pos.pos());
    }

    private record BlockedChunk(ResourceKey<Level> dimension, int x, int z) {
        private boolean isFull(final MinecraftServer server) {
            final ServerLevel level = server.getLevel(dimension);
            return level != null && level.getChunkSource().getChunkNow(x, z) != null;
        }
    }
}
