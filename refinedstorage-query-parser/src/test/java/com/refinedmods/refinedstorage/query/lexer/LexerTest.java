package com.refinedmods.refinedstorage.query.lexer;

import java.util.List;

import org.junit.jupiter.api.Test;

import static com.refinedmods.refinedstorage.query.lexer.TokenAssertions.assertPosition;
import static com.refinedmods.refinedstorage.query.lexer.TokenAssertions.assertRange;
import static com.refinedmods.refinedstorage.query.lexer.TokenAssertions.assertToken;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LexerTest {
    private static final LexerTokenMappings TEST_TOKEN_MAPPINGS = new LexerTokenMappings()
        .addMapping(new LexerTokenMapping("&&", TokenType.BIN_OP))
        .addMapping(new LexerTokenMapping("(", TokenType.PAREN_OPEN))
        .addMapping(new LexerTokenMapping(")", TokenType.PAREN_CLOSE))
        .addMapping(new LexerTokenMapping("+", TokenType.BIN_OP))
        .addMapping(new LexerTokenMapping("-", TokenType.BIN_OP))
        .addMapping(new LexerTokenMapping("||", TokenType.BIN_OP))
        .addMapping(new LexerTokenMapping("*", TokenType.BIN_OP))
        .addMapping(new LexerTokenMapping("/", TokenType.BIN_OP))
        .addMapping(new LexerTokenMapping("!", TokenType.UNARY_OP));

    private static final String SOURCE_NAME = "<test>";

    @Test
    void testInvalidCharacter() {
        // Act
        final LexerException e = assertThrows(LexerException.class, () -> getTokens("$hello"));

        // Assert
        assertThat(e.getMessage()).isEqualTo("Unexpected '$'");
        assertRange(e.getRange(), 1, 1, 1, 1);
    }

    @Test
    void testSingleIdentifier() {
        // Act
        final List<Token> tokens = getTokens("hel1lo");

        // Assert
        assertThat(tokens).hasSize(1);

        final Token token = tokens.getFirst();
        assertToken(token, "hel1lo", TokenType.IDENTIFIER);
        assertPosition(token.position(), SOURCE_NAME, 1, 1, 1, 6);
    }

    @Test
    void testMultipleIdentifiers() {
        // Act
        final List<Token> tokens = getTokens("hello wo1rld baz");

        // Assert
        assertThat(tokens).hasSize(3);

        final Token hello = tokens.getFirst();
        assertToken(hello, "hello", TokenType.IDENTIFIER);
        assertPosition(hello.position(), SOURCE_NAME, 1, 1, 1, 5);

        final Token world = tokens.get(1);
        assertToken(world, "wo1rld", TokenType.IDENTIFIER);
        assertPosition(world.position(), SOURCE_NAME, 1, 7, 1, 12);

        final Token baz = tokens.get(2);
        assertToken(baz, "baz", TokenType.IDENTIFIER);
        assertPosition(baz.position(), SOURCE_NAME, 1, 14, 1, 16);
    }

    @Test
    void testUnderscoreInIdentifier() {
        // Act
        final List<Token> tokens = getTokens("foo_bar");

        // Assert
        assertThat(tokens).hasSize(1);

        final Token token = tokens.getFirst();
        assertToken(token, "foo_bar", TokenType.IDENTIFIER);
        assertPosition(token.position(), SOURCE_NAME, 1, 1, 1, 7);
    }

    @Test
    void testSlashInIdentifier() {
        // Act
        final List<Token> tokens = getTokens("foo/bar");

        // Assert
        assertThat(tokens).hasSize(1);

        final Token token = tokens.getFirst();
        assertToken(token, "foo/bar", TokenType.IDENTIFIER);
        assertPosition(token.position(), SOURCE_NAME, 1, 1, 1, 7);
    }

    @Test
    void testUnderscoreAndSlashInIdentifier() {
        // Act
        final List<Token> tokens = getTokens("foo/bar_baz");

        // Assert
        assertThat(tokens).hasSize(1);

        final Token token = tokens.getFirst();
        assertToken(token, "foo/bar_baz", TokenType.IDENTIFIER);
        assertPosition(token.position(), SOURCE_NAME, 1, 1, 1, 11);
    }

    @Test
    void testMultipleUnderscoreAndSlashInIdentifier() {
        // Act
        final List<Token> tokens = getTokens("foo_bar/ba__z/quux_1/e2//d");

        // Assert
        assertThat(tokens).hasSize(1);

        final Token token = tokens.getFirst();
        assertToken(token, "foo_bar/ba__z/quux_1/e2//d", TokenType.IDENTIFIER);
        assertPosition(token.position(), SOURCE_NAME, 1, 1, 1, 26);
    }

    @Test
    void testSlashOperatorWithSlashInIdentifier() {
        // Act
        final List<Token> tokens = getTokens("/ foo/ /bar");

        // Assert
        assertThat(tokens).hasSize(4);

        final Token slash = tokens.getFirst();
        assertToken(slash, "/", TokenType.BIN_OP);
        assertPosition(slash.position(), SOURCE_NAME, 1, 1, 1, 1);

        final Token foo = tokens.get(1);
        assertToken(foo, "foo/", TokenType.IDENTIFIER);
        assertPosition(foo.position(), SOURCE_NAME, 1, 3, 1, 6);

        final Token slash2 = tokens.get(2);
        assertToken(slash2, "/", TokenType.BIN_OP);
        assertPosition(slash2.position(), SOURCE_NAME, 1, 8, 1, 8);

        final Token bar = tokens.get(3);
        assertToken(bar, "bar", TokenType.IDENTIFIER);
        assertPosition(bar.position(), SOURCE_NAME, 1, 9, 1, 11);
    }

    @Test
    void testSingleStringIdentifier() {
        // Act
        final List<Token> tokens = getTokens("\"h_el1lo\"");

        // Assert
        assertThat(tokens).hasSize(1);

        final Token token = tokens.getFirst();
        assertToken(token, "h_el1lo", TokenType.IDENTIFIER);
        assertPosition(token.position(), SOURCE_NAME, 1, 1, 1, 9);
    }

    @Test
    void testMultipleStringIdentifiers() {
        // Act
        final List<Token> tokens = getTokens("\"hello\" \"_World\" \"baz\"");

        // Assert
        assertThat(tokens).hasSize(3);

        final Token hello = tokens.getFirst();
        assertToken(hello, "hello", TokenType.IDENTIFIER);
        assertPosition(hello.position(), SOURCE_NAME, 1, 1, 1, 7);

        final Token world = tokens.get(1);
        assertToken(world, "_World", TokenType.IDENTIFIER);
        assertPosition(world.position(), SOURCE_NAME, 1, 9, 1, 16);

        final Token baz = tokens.get(2);
        assertToken(baz, "baz", TokenType.IDENTIFIER);
        assertPosition(baz.position(), SOURCE_NAME, 1, 18, 1, 22);
    }

    @Test
    void testEmptyStringIdentifier() {
        // Act
        final List<Token> tokens = getTokens("\"\"");

        // Assert
        assertThat(tokens).hasSize(1);

        final Token text = tokens.getFirst();
        assertToken(text, "", TokenType.IDENTIFIER);
        assertPosition(text.position(), SOURCE_NAME, 1, 1, 1, 2);
    }

    @Test
    void testUnexpectedEndOfString() {
        // Act
        final LexerException e = assertThrows(LexerException.class, () -> getTokens("\"hello"));

        // Assert
        assertThat(e.getMessage()).isEqualTo("Unexpected end of string");
        assertRange(e.getRange(), 1, 1, 1, 6);
    }

    @Test
    void testNewLines() {
        // Act
        final List<Token> tokens = getTokens("hello world\r\r\nbaz\n\n123");

        // Assert
        assertThat(tokens).hasSize(4);

        final Token hello = tokens.getFirst();
        assertToken(hello, "hello", TokenType.IDENTIFIER);
        assertPosition(hello.position(), SOURCE_NAME, 1, 1, 1, 5);

        final Token world = tokens.get(1);
        assertToken(world, "world", TokenType.IDENTIFIER);
        assertPosition(world.position(), SOURCE_NAME, 1, 7, 1, 11);

        final Token baz = tokens.get(2);
        assertToken(baz, "baz", TokenType.IDENTIFIER);
        assertPosition(baz.position(), SOURCE_NAME, 2, 1, 2, 3);

        final Token number = tokens.get(3);
        assertToken(number, "123", TokenType.INTEGER_NUMBER);
        assertPosition(number.position(), SOURCE_NAME, 4, 1, 4, 3);
    }

    @Test
    void testIntegerNumber() {
        // Act
        final List<Token> tokens = getTokens("123");

        // Assert
        assertThat(tokens).hasSize(1);

        final Token token = tokens.getFirst();
        assertToken(token, "123", TokenType.INTEGER_NUMBER);
        assertPosition(token.position(), SOURCE_NAME, 1, 1, 1, 3);
    }

    @Test
    void testIntegerNumberWithIdentifier() {
        // Act
        final List<Token> tokens = getTokens("123 test");

        // Assert
        assertThat(tokens).hasSize(2);

        final Token numberToken = tokens.getFirst();
        assertToken(numberToken, "123", TokenType.INTEGER_NUMBER);
        assertPosition(numberToken.position(), SOURCE_NAME, 1, 1, 1, 3);

        final Token identifierToken = tokens.get(1);
        assertToken(identifierToken, "test", TokenType.IDENTIFIER);
        assertPosition(identifierToken.position(), SOURCE_NAME, 1, 5, 1, 8);
    }

    @Test
    void testFloatingNumber() {
        // Act
        final List<Token> tokens = getTokens("123.45");

        // Assert
        assertThat(tokens).hasSize(1);

        final Token token = tokens.getFirst();
        assertToken(token, "123.45", TokenType.FLOATING_NUMBER);
        assertPosition(token.position(), SOURCE_NAME, 1, 1, 1, 6);
    }

    @Test
    void testFloatingNumberWithIdentifier() {
        // Act
        final List<Token> tokens = getTokens("123.4 test");

        // Assert
        assertThat(tokens).hasSize(2);

        final Token numberToken = tokens.getFirst();
        assertToken(numberToken, "123.4", TokenType.FLOATING_NUMBER);
        assertPosition(numberToken.position(), SOURCE_NAME, 1, 1, 1, 5);

        final Token identifierToken = tokens.get(1);
        assertToken(identifierToken, "test", TokenType.IDENTIFIER);
        assertPosition(identifierToken.position(), SOURCE_NAME, 1, 7, 1, 10);
    }

    @Test
    void testUnexpectedEndOfFloatingNumber() {
        // Act
        final LexerException e = assertThrows(LexerException.class, () -> getTokens("123."));

        // Assert
        assertThat(e.getMessage()).isEqualTo("Unexpected end of number");
        assertRange(e.getRange(), 1, 1, 1, 4);
    }

    @Test
    void testInvalidFloatingNumber() {
        // Act
        final LexerException e = assertThrows(LexerException.class, () -> getTokens("123.abc"));

        // Assert
        assertThat(e.getMessage()).isEqualTo("Invalid floating point number");
        assertRange(e.getRange(), 1, 1, 1, 4);
    }

    @Test
    void testIntegerNumberWithImmediateProceedingIdentifier() {
        // Act
        final List<Token> tokens = getTokens("123test");

        // Assert
        assertThat(tokens).hasSize(1);

        final Token token = tokens.getFirst();
        assertToken(token, "123test", TokenType.IDENTIFIER);
        assertPosition(token.position(), SOURCE_NAME, 1, 1, 1, 7);
    }

    @Test
    void testFloatingNumberWithImmediateProceedingIdentifier() {
        // Act
        final List<Token> tokens = getTokens("123.4test");

        // Assert
        assertThat(tokens).hasSize(1);

        final Token token = tokens.getFirst();
        assertToken(token, "123.4test", TokenType.IDENTIFIER);
        assertPosition(token.position(), SOURCE_NAME, 1, 1, 1, 9);
    }


    @Test
    void testIntegerNumberWithImmediateProceedingIdentifierAndAnotherIdentifier() {
        // Act
        final List<Token> tokens = getTokens("123test bla");

        // Assert
        assertThat(tokens).hasSize(2);

        final Token token = tokens.getFirst();
        assertToken(token, "123test", TokenType.IDENTIFIER);
        assertPosition(token.position(), SOURCE_NAME, 1, 1, 1, 7);

        final Token otherToken = tokens.get(1);
        assertToken(otherToken, "bla", TokenType.IDENTIFIER);
        assertPosition(otherToken.position(), SOURCE_NAME, 1, 9, 1, 11);
    }

    @Test
    void testFloatingNumberWithImmediateProceedingIdentifierAndAnotherIdentifier() {
        // Act
        final List<Token> tokens = getTokens("123.4test bla");

        // Assert
        assertThat(tokens).hasSize(2);

        final Token token = tokens.getFirst();
        assertToken(token, "123.4test", TokenType.IDENTIFIER);
        assertPosition(token.position(), SOURCE_NAME, 1, 1, 1, 9);

        final Token otherToken = tokens.get(1);
        assertToken(otherToken, "bla", TokenType.IDENTIFIER);
        assertPosition(otherToken.position(), SOURCE_NAME, 1, 11, 1, 13);
    }


    @Test
    void testNumberWithImmediateProceedingIdentifierEndsAtTokenMapping() {
        // Act
        final List<Token> tokens = getTokens("8/2 1.5k*3");

        // Assert
        assertThat(tokens).hasSize(6);

        assertToken(tokens.getFirst(), "8", TokenType.INTEGER_NUMBER);
        assertToken(tokens.get(1), "/", TokenType.BIN_OP);
        assertToken(tokens.get(2), "2", TokenType.INTEGER_NUMBER);
        assertToken(tokens.get(3), "1.5k", TokenType.IDENTIFIER);
        assertToken(tokens.get(4), "*", TokenType.BIN_OP);
        assertToken(tokens.get(5), "3", TokenType.INTEGER_NUMBER);

        assertPosition(tokens.getFirst().position(), SOURCE_NAME, 1, 1, 1, 1);
        assertPosition(tokens.get(1).position(), SOURCE_NAME, 1, 2, 1, 2);
        assertPosition(tokens.get(2).position(), SOURCE_NAME, 1, 3, 1, 3);
        assertPosition(tokens.get(3).position(), SOURCE_NAME, 1, 5, 1, 8);
        assertPosition(tokens.get(4).position(), SOURCE_NAME, 1, 9, 1, 9);
        assertPosition(tokens.get(5).position(), SOURCE_NAME, 1, 10, 1, 10);
    }

    @Test
    void testTokenMappings() {
        // Arrange
        final Lexer lexer = createLexer("()+-/*!&&||");

        // Act
        lexer.scan();

        // Assert
        final List<Token> tokens = lexer.getTokens();

        assertThat(tokens).hasSize(9);

        assertToken(tokens.getFirst(), "(", TokenType.PAREN_OPEN);
        assertToken(tokens.get(1), ")", TokenType.PAREN_CLOSE);
        assertToken(tokens.get(2), "+", TokenType.BIN_OP);
        assertToken(tokens.get(3), "-", TokenType.BIN_OP);
        assertToken(tokens.get(4), "/", TokenType.BIN_OP);
        assertToken(tokens.get(5), "*", TokenType.BIN_OP);
        assertToken(tokens.get(6), "!", TokenType.UNARY_OP);
        assertToken(tokens.get(7), "&&", TokenType.BIN_OP);
        assertToken(tokens.get(8), "||", TokenType.BIN_OP);

        assertPosition(tokens.getFirst().position(), SOURCE_NAME, 1, 1, 1, 1);
        assertPosition(tokens.get(1).position(), SOURCE_NAME, 1, 2, 1, 2);
        assertPosition(tokens.get(2).position(), SOURCE_NAME, 1, 3, 1, 3);
        assertPosition(tokens.get(3).position(), SOURCE_NAME, 1, 4, 1, 4);
        assertPosition(tokens.get(4).position(), SOURCE_NAME, 1, 5, 1, 5);
        assertPosition(tokens.get(5).position(), SOURCE_NAME, 1, 6, 1, 6);
        assertPosition(tokens.get(6).position(), SOURCE_NAME, 1, 7, 1, 7);
        assertPosition(tokens.get(7).position(), SOURCE_NAME, 1, 8, 1, 9);
        assertPosition(tokens.get(8).position(), SOURCE_NAME, 1, 10, 1, 11);
    }

    private Lexer createLexer(final String content) {
        return new Lexer(new Source(SOURCE_NAME, content), TEST_TOKEN_MAPPINGS);
    }

    private List<Token> getTokens(final String content) {
        final Lexer lexer = createLexer(content);
        lexer.scan();
        return lexer.getTokens();
    }
}
