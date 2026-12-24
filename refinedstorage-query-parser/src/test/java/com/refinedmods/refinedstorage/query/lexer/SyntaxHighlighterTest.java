package com.refinedmods.refinedstorage.query.lexer;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;

class SyntaxHighlighterTest {
    private static final int DEFAULT = 0xAAAAAA;
    private static final int WHITE = 0xFFFFFF;
    private static final int AQUA = 0x55FFFF;
    private static final int YELLOW = 0xFFFF55;
    private static final int GREEN = 0x55FF55;
    private static final SyntaxHighlighterColors COLORS = new SyntaxHighlighterColors(DEFAULT)
        .setColor(TokenType.IDENTIFIER, WHITE)
        .setColor(TokenType.UNARY_OP, AQUA)
        .setColor(TokenType.BIN_OP, AQUA)
        .setColor(TokenType.PAREN_OPEN, YELLOW)
        .setColor(TokenType.PAREN_CLOSE, YELLOW)
        .setColor(TokenType.INTEGER_NUMBER, GREEN)
        .setColor(TokenType.FLOATING_NUMBER, GREEN);

    private static Stream<Arguments> provideInput() {
        return Stream.of(
            Arguments.of("", Collections.emptyList()),
            Arguments.of(
                "    ",
                Arrays.asList(
                    new SyntaxHighlightedCharacter(" ", DEFAULT),
                    new SyntaxHighlightedCharacter(" ", DEFAULT),
                    new SyntaxHighlightedCharacter(" ", DEFAULT),
                    new SyntaxHighlightedCharacter(" ", DEFAULT)
                )
            ),
            Arguments.of(
                "    !e ",
                Arrays.asList(
                    new SyntaxHighlightedCharacter(" ", DEFAULT),
                    new SyntaxHighlightedCharacter(" ", DEFAULT),
                    new SyntaxHighlightedCharacter(" ", DEFAULT),
                    new SyntaxHighlightedCharacter(" ", DEFAULT),
                    new SyntaxHighlightedCharacter("!", AQUA),
                    new SyntaxHighlightedCharacter("e", WHITE),
                    new SyntaxHighlightedCharacter(" ", DEFAULT)
                )
            ),
            Arguments.of(
                "hello",
                Arrays.asList(
                    new SyntaxHighlightedCharacter("h", WHITE),
                    new SyntaxHighlightedCharacter("e", WHITE),
                    new SyntaxHighlightedCharacter("l", WHITE),
                    new SyntaxHighlightedCharacter("l", WHITE),
                    new SyntaxHighlightedCharacter("o", WHITE)
                )
            ),
            Arguments.of(
                "a_b/c",
                Arrays.asList(
                    new SyntaxHighlightedCharacter("a", WHITE),
                    new SyntaxHighlightedCharacter("_", WHITE),
                    new SyntaxHighlightedCharacter("b", WHITE),
                    new SyntaxHighlightedCharacter("/", WHITE),
                    new SyntaxHighlightedCharacter("c", WHITE)
                )
            ),
            Arguments.of(
                "!not&&",
                Arrays.asList(
                    new SyntaxHighlightedCharacter("!", AQUA),
                    new SyntaxHighlightedCharacter("n", WHITE),
                    new SyntaxHighlightedCharacter("o", WHITE),
                    new SyntaxHighlightedCharacter("t", WHITE),
                    new SyntaxHighlightedCharacter("&", AQUA),
                    new SyntaxHighlightedCharacter("&", AQUA)
                )
            ),
            Arguments.of(
                "(t)",
                Arrays.asList(
                    new SyntaxHighlightedCharacter("(", YELLOW),
                    new SyntaxHighlightedCharacter("t", WHITE),
                    new SyntaxHighlightedCharacter(")", YELLOW)
                )
            ),
            Arguments.of(
                "(123)",
                Arrays.asList(
                    new SyntaxHighlightedCharacter("(", YELLOW),
                    new SyntaxHighlightedCharacter("1", GREEN),
                    new SyntaxHighlightedCharacter("2", GREEN),
                    new SyntaxHighlightedCharacter("3", GREEN),
                    new SyntaxHighlightedCharacter(")", YELLOW)
                )
            ),
            Arguments.of(
                "(123.45)",
                Arrays.asList(
                    new SyntaxHighlightedCharacter("(", YELLOW),
                    new SyntaxHighlightedCharacter("1", GREEN),
                    new SyntaxHighlightedCharacter("2", GREEN),
                    new SyntaxHighlightedCharacter("3", GREEN),
                    new SyntaxHighlightedCharacter(".", GREEN),
                    new SyntaxHighlightedCharacter("4", GREEN),
                    new SyntaxHighlightedCharacter("5", GREEN),
                    new SyntaxHighlightedCharacter(")", YELLOW)
                )
            )
        );
    }

    @ParameterizedTest
    @MethodSource("provideInput")
    void testSyntaxHighlighting(final String text, final List<SyntaxHighlightedCharacter> expectedItems) {
        // Arrange
        final SyntaxHighlighter syntaxHighlighter = new SyntaxHighlighter(COLORS);

        final Lexer lexer = new Lexer(new Source("test", text), LexerTokenMappings.DEFAULT_MAPPINGS);
        lexer.scan();

        // Act
        final List<SyntaxHighlightedCharacter> characters = syntaxHighlighter.highlight(text, lexer.getTokens());

        // Assert
        assertThat(characters).usingRecursiveFieldByFieldElementComparator().isEqualTo(expectedItems);
    }
}
