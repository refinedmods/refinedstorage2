package com.refinedmods.refinedstorage.common.support.amount;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class LongAmountOperationsTest {
    private final AmountOperations<Long> sut = LongAmountOperations.INSTANCE;

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "5|5",
        "8*26|208",
        "3g|3000000000",
        "9223372036854775807|9223372036854775807"
    })
    void shouldParseWholeNumber(final String expression, final long expected) {
        // Act
        final var result = sut.parse(expression);

        // Assert
        assertThat(result).contains(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "7/2",
        "9223372036854775808",
        "abc"
    })
    void shouldNotParseFractionOrOutOfRangeOrInvalidExpression(final String expression) {
        // Act
        final var result = sut.parse(expression);

        // Assert
        assertThat(result).isEmpty();
    }
}
