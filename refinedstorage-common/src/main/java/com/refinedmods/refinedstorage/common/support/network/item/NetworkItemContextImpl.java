package com.refinedmods.refinedstorage.common.support.network.item;

import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.node.GraphNetworkComponent;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.support.network.item.NetworkItemContext;
import com.refinedmods.refinedstorage.common.api.support.network.item.NetworkItemPlayerValidator;
import com.refinedmods.refinedstorage.common.api.support.network.item.NetworkItemTargetBlockEntity;
import com.refinedmods.refinedstorage.common.api.support.slotreference.PlayerSlotReference;
import com.refinedmods.refinedstorage.common.support.slotreference.PlayerSlotReferenceEnergyItemContext;

import java.util.Optional;

import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

class NetworkItemContextImpl implements NetworkItemContext {
    private final Player player;
    private final NetworkItemPlayerValidator.PlayerCoordinates coordinates;
    private final PlayerSlotReference playerSlotReference;
    private final PlayerSlotReferenceEnergyItemContext energyItemContext;
    @Nullable
    private final GlobalPos networkLocation;

    @SuppressWarnings("resource")
    NetworkItemContextImpl(
        final Player player,
        final PlayerSlotReference playerSlotReference,
        @Nullable final GlobalPos networkLocation
    ) {
        this.player = player;
        // We copy the player position and dimension
        // as it can change after opening the network bound item (opening while walking)
        // and could cause the network not being accessible anymore (due to being out of range of a transmitter).
        // If the network is no longer accessible, certain assumptions will break (e.g. grid watcher can no longer
        // be removed after it was added).
        this.coordinates = new NetworkItemPlayerValidator.PlayerCoordinates(
            player.level().dimension(),
            new Vec3(player.position().x, player.position().y, player.position().z)
        );
        this.playerSlotReference = playerSlotReference;
        this.energyItemContext = new PlayerSlotReferenceEnergyItemContext(player, playerSlotReference);
        this.networkLocation = networkLocation;
    }

    @Override
    public Optional<Network> resolveNetwork(final boolean force) {
        return resolveNetworkIgnoringRange(force).filter(network -> force || isInRange(network));
    }

    @Override
    public boolean isBound() {
        return networkLocation != null;
    }

    @Override
    public boolean isOutOfRange() {
        return resolveNetworkIgnoringRange(false).map(network -> !isInRange(network)).orElse(false);
    }

    private Optional<Network> resolveNetworkIgnoringRange(final boolean force) {
        if (networkLocation == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(player.level().getServer())
            .map(server -> server.getLevel(networkLocation.dimension()))
            .filter(level -> force || level.isLoaded(networkLocation.pos()))
            .map(level -> level.getBlockEntity(networkLocation.pos()))
            .filter(NetworkItemTargetBlockEntity.class::isInstance)
            .map(NetworkItemTargetBlockEntity.class::cast)
            .map(NetworkItemTargetBlockEntity::getNetworkForItem);
    }

    private boolean isInRange(final Network network) {
        return network.getComponent(GraphNetworkComponent.class)
            .getContainers(NetworkItemPlayerValidator.class)
            .stream()
            .anyMatch(validator -> validator.isValid(coordinates));
    }

    @Override
    public boolean isActive() {
        final ItemStack stack = playerSlotReference.get(player);
        if (!RefinedStorageApi.INSTANCE.isEnergyRequired()) {
            return true;
        }
        return Platform.INSTANCE.getEnergyStorage(stack, energyItemContext)
            .map(energyStorage -> energyStorage.getStored() > 0)
            .orElse(true);
    }

    @Override
    public void drainEnergy(final long amount) {
        final ItemStack stack = playerSlotReference.get(player);
        Platform.INSTANCE.getEnergyStorage(stack, energyItemContext).ifPresent(
            energyStorage -> energyStorage.extract(amount, Action.EXECUTE)
        );
    }
}
