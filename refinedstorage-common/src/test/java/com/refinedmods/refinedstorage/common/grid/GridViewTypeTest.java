package com.refinedmods.refinedstorage.common.grid;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class GridViewTypeTest {
    @ParameterizedTest
    @CsvSource({
        "ALL, false, 0, true",
        "ALL, false, 10, true",
        "ALL, true, 0, true",
        "ALL, true, 10, true",
        "AUTOCRAFTABLE, false, 0, false",
        "AUTOCRAFTABLE, false, 10, false",
        "AUTOCRAFTABLE, true, 0, true",
        "AUTOCRAFTABLE, true, 10, true",
        "NON_AUTOCRAFTABLE, false, 0, true",
        "NON_AUTOCRAFTABLE, false, 10, true",
        "NON_AUTOCRAFTABLE, true, 0, false",
        "NON_AUTOCRAFTABLE, true, 10, false",
        "STORED, false, 0, false",
        "STORED, false, 1, true",
        "STORED, true, 0, false",
        "STORED, true, 1, true"
    })
    void shouldAcceptResource(final GridViewType viewType,
                              final boolean autocraftable,
                              final long amount,
                              final boolean expectedAccepted) {
        // Act
        final boolean accepted = viewType.accepts(autocraftable, amount);

        // Assert
        assertThat(accepted).isEqualTo(expectedAccepted);
    }
}
