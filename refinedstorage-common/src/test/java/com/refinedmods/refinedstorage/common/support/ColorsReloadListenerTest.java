package com.refinedmods.refinedstorage.common.support;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.util.profiling.InactiveProfiler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class ColorsReloadListenerTest {
    @TempDir
    private Path tempDir;

    private final ColorsReloadListener sut = new ColorsReloadListener();

    @Test
    void shouldProvideEveryColorInBundledColors() throws URISyntaxException {
        // Arrange
        final MultiPackResourceManager resourceManager = createResourceManager(bundledPack());

        // Act
        final Map<String, Integer> colors = sut.prepare(resourceManager, InactiveProfiler.INSTANCE);

        // Assert
        assertThat(colors).containsOnlyKeys(Colors.SETTERS.keySet());
    }

    @Test
    void shouldApplyBundledColors() throws URISyntaxException {
        // Arrange
        final MultiPackResourceManager resourceManager = createResourceManager(bundledPack());

        // Act
        reload(resourceManager);

        // Assert
        assertThat(Colors.textDark).isEqualTo(0xFF404040);
        assertThat(Colors.gridSlotAutocraftable).isEqualTo(0x80FFA500);
    }

    @Test
    void shouldOverrideOnlyTheColorsInAHigherPack() throws URISyntaxException, IOException {
        // Arrange
        final MultiPackResourceManager resourceManager = createResourceManager(
            bundledPack(),
            pack("override", "{\"text_dark\": \"#FF123456\"}")
        );

        // Act
        reload(resourceManager);

        // Assert
        assertThat(Colors.textDark).isEqualTo(0xFF123456);
        assertThat(Colors.textLight).isEqualTo(0xFFFFFFFF);
    }

    @Test
    void shouldUseTheHighestPackWhenSeveralPacksOverrideAColor() throws URISyntaxException, IOException {
        // Arrange
        final MultiPackResourceManager resourceManager = createResourceManager(
            bundledPack(),
            pack("lower", "{\"text_dark\": \"#FF111111\"}"),
            pack("higher", "{\"text_dark\": \"#FF222222\"}")
        );

        // Act
        reload(resourceManager);

        // Assert
        assertThat(Colors.textDark).isEqualTo(0xFF222222);
    }

    @Test
    void shouldIgnoreInvalidAndUnknownColors() throws URISyntaxException, IOException {
        // Arrange
        final MultiPackResourceManager resourceManager = createResourceManager(
            bundledPack(),
            pack("invalid", "{\"text_dark\": \"not a color\", \"unknown_color\": \"#FF123456\"}")
        );

        // Act
        final Map<String, Integer> colors = sut.prepare(resourceManager, InactiveProfiler.INSTANCE);
        sut.apply(colors, resourceManager, InactiveProfiler.INSTANCE);

        // Assert
        assertThat(colors).doesNotContainKey("unknown_color");
        assertThat(Colors.textDark).isEqualTo(0xFF404040);
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"FF123456\"", "\"#123456\"", "\"#FF12345G\"", "\"#-1234567\"", "\"#FF1234567\"", "123"})
    void shouldIgnoreColorsThatAreNotWrittenAsAarrggbb(final String color) throws URISyntaxException, IOException {
        // Arrange
        final MultiPackResourceManager resourceManager = createResourceManager(
            bundledPack(),
            pack("invalid", "{\"text_dark\": " + color + "}")
        );

        // Act
        reload(resourceManager);

        // Assert
        assertThat(Colors.textDark).isEqualTo(0xFF404040);
    }

    @Test
    void shouldAcceptLowercaseHexDigits() throws URISyntaxException, IOException {
        // Arrange
        final MultiPackResourceManager resourceManager = createResourceManager(
            bundledPack(),
            pack("lowercase", "{\"text_dark\": \"#80abcdef\"}")
        );

        // Act
        reload(resourceManager);

        // Assert
        assertThat(Colors.textDark).isEqualTo(0x80ABCDEF);
    }

    @Test
    void shouldIgnoreAPackThatIsNotValidJson() throws URISyntaxException, IOException {
        // Arrange
        final MultiPackResourceManager resourceManager = createResourceManager(
            bundledPack(),
            pack("broken", "{\"text_dark\": ")
        );

        // Act
        reload(resourceManager);

        // Assert
        assertThat(Colors.textDark).isEqualTo(0xFF404040);
    }

    @Test
    void shouldRestoreBundledColorsWhenAPackIsRemoved() throws URISyntaxException, IOException {
        // Arrange
        reload(createResourceManager(bundledPack(), pack("override", "{\"text_dark\": \"#FF123456\"}")));

        // Act
        reload(createResourceManager(bundledPack()));

        // Assert
        assertThat(Colors.textDark).isEqualTo(0xFF404040);
    }

    private void reload(final MultiPackResourceManager resourceManager) {
        sut.apply(sut.prepare(resourceManager, InactiveProfiler.INSTANCE), resourceManager, InactiveProfiler.INSTANCE);
    }

    private static MultiPackResourceManager createResourceManager(final PackResources... packs) {
        return new MultiPackResourceManager(PackType.CLIENT_RESOURCES, new ArrayList<>(List.of(packs)));
    }

    private static PackResources bundledPack() throws URISyntaxException {
        final Path colors = Path.of(Objects.requireNonNull(
            ColorsReloadListenerTest.class.getResource("/assets/refinedstorage/colors.json")
        ).toURI());
        return createPack("bundled", colors.getParent().getParent().getParent());
    }

    private PackResources pack(final String id, final String colors) throws IOException {
        final Path root = tempDir.resolve(id);
        final Path file = root.resolve("assets/refinedstorage/colors.json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, colors);
        return createPack(id, root);
    }

    private static PackResources createPack(final String id, final Path root) {
        return new PathPackResources(
            new PackLocationInfo(id, Component.literal(id), PackSource.DEFAULT, Optional.empty()),
            root
        );
    }
}
