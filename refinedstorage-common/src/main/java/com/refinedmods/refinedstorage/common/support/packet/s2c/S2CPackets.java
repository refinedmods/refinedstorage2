package com.refinedmods.refinedstorage.common.support.packet.s2c;

import com.refinedmods.refinedstorage.api.autocrafting.preview.Preview;
import com.refinedmods.refinedstorage.api.autocrafting.preview.TreePreview;
import com.refinedmods.refinedstorage.api.autocrafting.status.TaskStatus;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeId;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNodeTypeId;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.storage.tracked.TrackedResource;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.grid.GridStatus;
import com.refinedmods.refinedstorage.common.api.networking.NetworkMonitorDeviceType;
import com.refinedmods.refinedstorage.common.api.storage.StorageInfo;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;
import com.refinedmods.refinedstorage.common.autocrafting.autocraftermanager.AutocrafterManagerStatus;
import com.refinedmods.refinedstorage.common.autocrafting.monitor.AutocraftingMonitorStatus;
import com.refinedmods.refinedstorage.common.networking.NetworkMonitorDevice;
import com.refinedmods.refinedstorage.common.networking.NetworkMonitorNetworkStatistics;
import com.refinedmods.refinedstorage.common.networking.NetworkMonitorStatus;
import com.refinedmods.refinedstorage.common.networking.NetworkTransmitterData;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

public final class S2CPackets {
    private S2CPackets() {
    }

    public static void sendEnergyInfo(final ServerPlayer player, final long stored, final long capacity) {
        Platform.INSTANCE.sendPacketToClient(player, new EnergyInfoPacket(stored, capacity));
    }

    public static void sendWirelessTransmitterData(final ServerPlayer player, final int range, final boolean active) {
        Platform.INSTANCE.sendPacketToClient(player, new WirelessTransmitterDataPacket(range, active));
    }

    public static void sendGridStatus(final ServerPlayer player, final GridStatus status) {
        Platform.INSTANCE.sendPacketToClient(player, new GridStatusPacket(status));
    }

    public static void sendAutocrafterManagerStatus(final ServerPlayer player, final AutocrafterManagerStatus status) {
        Platform.INSTANCE.sendPacketToClient(player, new AutocrafterManagerStatusPacket(status));
    }

    public static void sendGridUpdate(final ServerPlayer player,
                                      final PlatformResourceKey resource,
                                      final long change,
                                      @Nullable final TrackedResource trackedResource) {
        Platform.INSTANCE.sendPacketToClient(player, new GridUpdatePacket(
            resource,
            change,
            Optional.ofNullable(trackedResource)
        ));
    }

    public static void sendGridClear(final ServerPlayer player) {
        Platform.INSTANCE.sendPacketToClient(player, GridClearPacket.INSTANCE);
    }

    public static void sendResourceSlotUpdate(final ServerPlayer player,
                                              @Nullable final ResourceAmount resourceAmount,
                                              final int slotIndex) {
        Platform.INSTANCE.sendPacketToClient(player, new ResourceSlotUpdatePacket(
            slotIndex,
            Optional.ofNullable(resourceAmount)
        ));
    }

    public static void sendStorageInfoResponse(final ServerPlayer player,
                                               final UUID id,
                                               final StorageInfo storageInfo) {
        Platform.INSTANCE.sendPacketToClient(
            player,
            new StorageInfoResponsePacket(
                id,
                storageInfo.stored(),
                storageInfo.capacity(),
                Optional.ofNullable(storageInfo.type())
            )
        );
    }

    public static void sendNetworkTransmitterStatus(final ServerPlayer player, final NetworkTransmitterData status) {
        Platform.INSTANCE.sendPacketToClient(
            player,
            new NetworkTransmitterStatusPacket(status.error(), status.transmitting(), status.message())
        );
    }

    public static void sendMessage(final ServerPlayer player, final Component title, final Component message) {
        Platform.INSTANCE.sendPacketToClient(player, new MessagePacket(title, message));
    }

    public static void sendPatternGridAllowedAlternativesUpdate(final ServerPlayer player,
                                                                final int index,
                                                                final Set<Identifier> ids) {
        Platform.INSTANCE.sendPacketToClient(player, new PatternGridAllowedAlternativesUpdatePacket(index, ids));
    }

    public static void sendAutocrafterNameUpdate(final ServerPlayer player, final Component name) {
        Platform.INSTANCE.sendPacketToClient(player, new AutocrafterNameUpdatePacket(name));
    }

    public static void sendAutocrafterLockedUpdate(final ServerPlayer player, final boolean locked) {
        Platform.INSTANCE.sendPacketToClient(player, new AutocrafterLockedUpdatePacket(locked));
    }

    public static void sendAutocraftingPreviewResponse(final ServerPlayer player,
                                                       final UUID id,
                                                       final Preview preview) {
        Platform.INSTANCE.sendPacketToClient(player, new AutocraftingPreviewResponsePacket(id, preview));
    }

    public static void sendAutocraftingTreePreviewResponse(final ServerPlayer player,
                                                           final UUID id,
                                                           final TreePreview preview) {
        Platform.INSTANCE.sendPacketToClient(player, new AutocraftingTreePreviewResponsePacket(id, preview));
    }

    public static void sendAutocraftingPreviewCancelResponse(final ServerPlayer player) {
        Platform.INSTANCE.sendPacketToClient(player, AutocraftingPreviewCancelResponsePacket.INSTANCE);
    }

    public static void sendAutocraftingPreviewMaxAmountResponse(final ServerPlayer player, final long maxAmount) {
        Platform.INSTANCE.sendPacketToClient(player, new AutocraftingPreviewMaxAmountResponsePacket(maxAmount));
    }

    public static void sendAutocraftingResponse(final ServerPlayer player,
                                                final UUID id,
                                                final boolean success) {
        Platform.INSTANCE.sendPacketToClient(player, new AutocraftingResponsePacket(id, success));
    }

    public static void sendAutocraftingMonitorTaskAdded(final ServerPlayer player, final TaskStatus taskStatus) {
        Platform.INSTANCE.sendPacketToClient(player, new AutocraftingMonitorTaskAddedPacket(taskStatus));
    }

    public static void sendAutocraftingMonitorTaskRemoved(final ServerPlayer player, final TaskId taskId) {
        Platform.INSTANCE.sendPacketToClient(player, new AutocraftingMonitorTaskRemovedPacket(taskId));
    }

    public static void sendAutocraftingMonitorTaskStatusChanged(final ServerPlayer player,
                                                                final TaskStatus taskStatus) {
        Platform.INSTANCE.sendPacketToClient(player, new AutocraftingMonitorTaskStatusChangedPacket(taskStatus));
    }

    public static void sendAutocraftingMonitorStatus(final ServerPlayer player,
                                                     final AutocraftingMonitorStatus status) {
        Platform.INSTANCE.sendPacketToClient(player, new AutocraftingMonitorStatusPacket(status));
    }

    public static void sendGridAutocraftingTaskAdded(final ServerPlayer player,
                                                     final PlatformResourceKey resource,
                                                     final TaskId taskId) {
        Platform.INSTANCE.sendPacketToClient(player, new GridAutocraftingTaskAddedPacket(resource, taskId));
    }

    public static void sendGridAutocraftingTaskRemoved(final ServerPlayer player, final TaskId taskId) {
        Platform.INSTANCE.sendPacketToClient(player, new GridAutocraftingTaskRemovedPacket(taskId));
    }

    public static void sendGridAutocraftingTasksUpdate(final ServerPlayer player, final List<TaskStatus> statuses) {
        Platform.INSTANCE.sendPacketToClient(player, new GridAutocraftingTasksUpdatePacket(statuses));
    }

    public static void sendExportingIndicatorUpdate(
        final ServerPlayer player,
        final List<ExportingIndicatorUpdatePacket.UpdatedIndicator> indicators
    ) {
        Platform.INSTANCE.sendPacketToClient(player, new ExportingIndicatorUpdatePacket(indicators));
    }

    public static void sendNetworkMonitorDeviceAdded(final ServerPlayer player,
                                                     final MonitorNodeTypeId groupId,
                                                     final NetworkMonitorDeviceType type,
                                                     final NetworkMonitorDevice device) {
        Platform.INSTANCE.sendPacketToClient(player, new NetworkMonitorDeviceAddedPacket(groupId.id(), type,
            device));
    }

    public static void sendNetworkMonitorDeviceUpdated(final ServerPlayer player,
                                                       final MonitorNodeId deviceId,
                                                       final long energyUsage,
                                                       final boolean active) {
        Platform.INSTANCE.sendPacketToClient(player, new NetworkMonitorDeviceUpdatedPacket(deviceId.id(),
            energyUsage, active));
    }

    public static void sendNetworkMonitorDeviceRemoved(final ServerPlayer player, final MonitorNodeId nodeId) {
        Platform.INSTANCE.sendPacketToClient(player, new NetworkMonitorDeviceRemovedPacket(nodeId.id()));
    }

    public static void sendNetworkMonitorStatus(final ServerPlayer player, final NetworkMonitorStatus status) {
        Platform.INSTANCE.sendPacketToClient(player, new NetworkMonitorStatusPacket(status));
    }

    public static void sendNetworkMonitorDetailsUpdate(final ServerPlayer player,
                                                       @Nullable final MonitorNodeId deviceId,
                                                       final NetworkNodeDetails details) {
        Platform.INSTANCE.sendPacketToClient(player, new NetworkMonitorDetailsUpdatePacket(
            Optional.ofNullable(deviceId).map(MonitorNodeId::id), details));
    }

    public static void sendNetworkMonitorDetailsResourceUpdate(final ServerPlayer player,
                                                               final PlatformResourceKey resource,
                                                               final long change,
                                                               final long stored,
                                                               final long capacity) {
        Platform.INSTANCE.sendPacketToClient(player,
            new NetworkMonitorDetailsResourceUpdatePacket(resource, change, stored, capacity));
    }

    public static void sendNetworkMonitorDetailsEnergyUpdate(final ServerPlayer player,
                                                             final long stored,
                                                             final long capacity) {
        Platform.INSTANCE.sendPacketToClient(player, new NetworkMonitorDetailsEnergyUpdatePacket(stored, capacity));
    }

    public static void sendNetworkMonitorNetworkStatisticsUpdate(
        final ServerPlayer player,
        final NetworkMonitorNetworkStatistics networkStatistics
    ) {
        Platform.INSTANCE.sendPacketToClient(player,
            new NetworkMonitorNetworkStatisticsUpdatePacket(networkStatistics));
    }
}
