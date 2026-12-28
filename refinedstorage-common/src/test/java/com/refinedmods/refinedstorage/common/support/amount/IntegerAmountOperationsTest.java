package com.refinedmods.refinedstorage.common.support.amount;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class IntegerAmountOperationsTest {
    private final AmountOperations<Integer> sut = IntegerAmountOperations.INSTANCE;

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "5|5",
        "-5|-5",
        "8*26|208",
        "6/2|3",
        "1.5*2|3",
        "2.0|2",
        "1.5k|1500",
        "2147483647|2147483647",
        "-2147483648|-2147483648"
    })
    void shouldParseWholeNumber(final String expression, final int expected) {
        // Act
        final var result = sut.parse(expression);

        // Assert
        assertThat(result).contains(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "7/2",
        "1.5",
        "1/3*3",
        "2147483648",
        "-2147483649",
        "3g",
        "abc",
        "1/0"
    })
    void shouldNotParseFractionOrOutOfRangeOrInvalidExpression(final String expression) {
        // Act
        final var result = sut.parse(expression);

        // Assert
        assertThat(result).isEmpty();
    }
}
