package com.refinedmods.refinedstorage.common.support.amount;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class DoubleAmountOperationsTest {
    private final AmountOperations<Double> sut = DoubleAmountOperations.INSTANCE;

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "5|5",
        "-5|-5",
        "+5|5",
        "007|7",
        "1.5|1.5",
        "  12  |12",
        "8*26|208",
        "1+2|3",
        "5-8|-3",
        "7/2|3.5",
        "1/4|0.25",
        "1+2*3|7",
        "10-4-3|3",
        "24/4/2|3",
        "8/2*4|16",
        "(1+2)*3|9",
        "((2))|2",
        "2*(3+(4-1))|12",
        "-(2+3)|-5",
        "--5|5",
        "2*-3|-6",
        "2 * ( 3 + 4 )|14",
        "0.1+0.2|0.3",
        "1k|1000",
        "1K|1000",
        "1.5k|1500",
        "1m|1000000",
        "1M|1000000",
        "2g|2000000000",
        "2G|2000000000",
        "3t|3000000000000",
        "3T|3000000000000",
        "1k+1|1001",
        "8*1.5k|12000",
        "-2k|-2000"
    })
    void shouldParseExpression(final String expression, final double expected) {
        // Act
        final var result = sut.parse(expression);

        // Assert
        assertThat(result).contains(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "   ",
        "abc",
        "5a",
        "k",
        "1kk",
        "1 k",
        "1x",
        "1.2.3",
        ".",
        ".5",
        "2.",
        "-",
        "1+",
        "*2",
        "1**2",
        "1 2",
        "(1+2",
        "1+2)",
        "()",
        "(1)k",
        "1/0",
        "1/(2-2)",
        "1e5",
        "NaN",
        "Infinity",
        "0x10",
        "5d"
    })
    void shouldNotParseInvalidExpression(final String expression) {
        // Act
        final var result = sut.parse(expression);

        // Assert
        assertThat(result).isEmpty();
    }
}
