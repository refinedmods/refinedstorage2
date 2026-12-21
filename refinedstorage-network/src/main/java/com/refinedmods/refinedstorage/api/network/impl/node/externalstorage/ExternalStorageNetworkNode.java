package com.refinedmods.refinedstorage.api.network.impl.node.externalstorage;

import com.refinedmods.refinedstorage.api.network.impl.node.ConfigurableEnergyNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.MergedStorageContentsNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.impl.node.StorageConfigurationDetails;
import com.refinedmods.refinedstorage.api.network.impl.node.StorageContentsChangedEvent;
import com.refinedmods.refinedstorage.api.network.impl.node.StorageContentsNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.impl.storage.NetworkNodeStorageConfiguration;
import com.refinedmods.refinedstorage.api.network.impl.storage.StorageConfiguration;
import com.refinedmods.refinedstorage.api.network.node.MergedNetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeDetails;
import com.refinedmods.refinedstorage.api.network.node.NetworkNodeType;
import com.refinedmods.refinedstorage.api.network.node.StorageNetworkNodeDetailsProvider;
import com.refinedmods.refinedstorage.api.network.storage.StorageProvider;
import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Storage;
import com.refinedmods.refinedstorage.api.storage.composite.ParentComposite;
import com.refinedmods.refinedstorage.api.storage.composite.PriorityProvider;
import com.refinedmods.refinedstorage.api.storage.external.ExternalStorage;
import com.refinedmods.refinedstorage.api.storage.external.ExternalStorageProvider;
import com.refinedmods.refinedstorage.api.storage.tracked.TrackedStorageRepository;

import java.util.List;
import java.util.function.LongSupplier;

import org.jspecify.annotations.Nullable;

public class ExternalStorageNetworkNode extends ConfigurableEnergyNetworkNode
    implements StorageProvider, StorageNetworkNodeDetailsProvider {
    private final StorageConfiguration storageConfiguration;
    private final ExposedExternalStorage storage;
    private final ParentComposite contentsListener = new ContentsListener();
    @Nullable
    private ExternalStorage externalStorage;

    public ExternalStorageNetworkNode(final NetworkNodeType type,
                                      final long energyUsage,
                                      final LongSupplier clock) {
        super(type, energyUsage);
        this.storageConfiguration = new NetworkNodeStorageConfiguration(this);
        this.storage = new ExposedExternalStorage(storageConfiguration, clock);
    }

    public StorageConfiguration getStorageConfiguration() {
        return storageConfiguration;
    }

    public void setTrackingRepository(final TrackedStorageRepository trackingRepository) {
        storage.setTrackingRepository(trackingRepository);
    }

    public void initialize(final ExternalStorageProvider provider) {
        storage.tryClearDelegate();
        if (externalStorage != null) {
            externalStorage.onRemovedFromComposite(contentsListener);
        }
        externalStorage = new ExternalStorage(provider, storage);
        externalStorage.onAddedIntoComposite(contentsListener);
        if (isActive()) {
            setVisible(true);
        }
        notifyListeners(new ExternalStorageReloadedEvent());
    }

    @Override
    protected void onActiveChanged(final boolean newActive) {
        super.onActiveChanged(newActive);
        setVisible(newActive);
    }

    public boolean detectChanges() {
        return storage.detectChanges();
    }

    @Override
    public Storage getStorage() {
        return storage;
    }

    @Override
    public PriorityProvider getPriority() {
        return storageConfiguration;
    }

    private long getStored() {
        return externalStorage == null ? 0 : externalStorage.getStored();
    }

    @Override
    public NetworkNodeDetails createDetails() {
        final List<ResourceAmount> contents = externalStorage == null
            ? List.of()
            : List.copyOf(externalStorage.getAll());
        return new StorageContentsNetworkNodeDetails(getEnergyUsage(), isActive(), getStored(),
            StorageConfigurationDetails.of(storageConfiguration), contents);
    }

    @Override
    public void mergeDetails(final MergedNetworkNodeDetails details) {
        super.mergeDetails(details);
        final MergedStorageContentsNetworkNodeDetails contents = details.getOrCreate(
            MergedStorageContentsNetworkNodeDetails.ELEMENT
        );
        contents.merge(getStored(), 0, false);
        if (externalStorage != null) {
            externalStorage.getAll().forEach(contents.getContents()::add);
        }
    }

    private void setVisible(final boolean visible) {
        if (visible) {
            if (externalStorage == null) {
                return;
            }
            storage.setDelegate(externalStorage);
        } else {
            storage.tryClearDelegate();
        }
    }

    private class ContentsListener implements ParentComposite {
        @Override
        public void onSourceAddedToChild(final Storage source) {
            // no op
        }

        @Override
        public void onSourceRemovedFromChild(final Storage source) {
            // no op
        }

        @Override
        public void addToCache(final ResourceKey resource, final long amount) {
            onContentsChanged(resource, amount);
        }

        @Override
        public void removeFromCache(final ResourceKey resource, final long amount) {
            onContentsChanged(resource, -amount);
        }

        private void onContentsChanged(final ResourceKey resource, final long change) {
            if (!hasListeners()) {
                return;
            }
            notifyListeners(new StorageContentsChangedEvent(resource, change, getStored(), 0));
        }
    }
}
