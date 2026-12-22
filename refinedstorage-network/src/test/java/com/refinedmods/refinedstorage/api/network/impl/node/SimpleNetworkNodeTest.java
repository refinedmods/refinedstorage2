package com.refinedmods.refinedstorage.api.network.impl.node;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@SuppressWarnings("deprecation")
class SimpleNetworkNodeTest {
    @Test
    void shouldUseInitialEnergyUsage() {
        // Act
        final SimpleNetworkNode sut = new SimpleNetworkNode(10);

        // Assert
        assertThat(sut.getEnergyUsage()).isEqualTo(10);
    }

    @Test
    void shouldChangeEnergyUsage() {
        // Arrange
        final SimpleNetworkNode sut = new SimpleNetworkNode(10);

        // Act
        sut.setEnergyUsage(20);

        // Assert
        assertThat(sut.getEnergyUsage()).isEqualTo(20);
    }
}
