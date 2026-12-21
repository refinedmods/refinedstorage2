package com.refinedmods.refinedstorage.network.test;

import com.refinedmods.refinedstorage.api.network.impl.node.ConfigurableEnergyNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.controller.ControllerNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.detector.DetectorNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.exporter.ExporterNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.externalstorage.ExternalStorageNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.grid.GridNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.iface.InterfaceNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.importer.ImporterNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.monitor.MonitorNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.patternprovider.PatternProviderNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.relay.RelayInputNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.relay.RelayOutputNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.storage.StorageNetworkNode;
import com.refinedmods.refinedstorage.api.network.impl.node.storagetransfer.StorageTransferNetworkNode;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@NetworkTest
@SetupNetwork
class NetworkNodeFactoryTest {
    @AddNetworkNode
    ControllerNetworkNode controller;
    @AddNetworkNode
    ExporterNetworkNode exporter;
    @AddNetworkNode
    GridNetworkNode grid;
    @AddNetworkNode
    ImporterNetworkNode importer;
    @AddNetworkNode
    ConfigurableEnergyNetworkNode simple;
    @AddNetworkNode
    StorageNetworkNode storage;
    @AddNetworkNode
    InterfaceNetworkNode interfaceNode;
    @AddNetworkNode
    ExternalStorageNetworkNode externalStorage;
    @AddNetworkNode
    DetectorNetworkNode detector;
    @AddNetworkNode
    RelayInputNetworkNode relayInput;
    @AddNetworkNode
    RelayOutputNetworkNode relayOutput;
    @AddNetworkNode
    StorageTransferNetworkNode storageTransfer;
    @AddNetworkNode
    PatternProviderNetworkNode patternProvider;
    @AddNetworkNode
    MonitorNetworkNode monitor;

    @Test
    void testInitialization() {
        // Assert
        assertThat(this).hasNoNullFieldsOrProperties();
    }
}
