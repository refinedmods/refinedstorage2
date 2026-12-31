package com.refinedmods.refinedstorage.common.grid.screen;

import com.refinedmods.refinedstorage.query.lexer.Lexer;
import com.refinedmods.refinedstorage.query.lexer.LexerException;
import com.refinedmods.refinedstorage.query.lexer.LexerTokenMappings;
import com.refinedmods.refinedstorage.query.lexer.Source;
import com.refinedmods.refinedstorage.query.lexer.SyntaxHighlightedCharacter;
import com.refinedmods.refinedstorage.query.lexer.SyntaxHighlighter;
import com.refinedmods.refinedstorage.query.lexer.SyntaxHighlighterColors;
import com.refinedmods.refinedstorage.query.lexer.TokenType;

import java.util.List;
import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import static com.refinedmods.refinedstorage.common.support.Colors.gridFilterQuery;
import static com.refinedmods.refinedstorage.common.support.Colors.searchSyntaxIdentifier;
import static com.refinedmods.refinedstorage.common.support.Colors.searchSyntaxNumber;
import static com.refinedmods.refinedstorage.common.support.Colors.searchSyntaxOperator;
import static com.refinedmods.refinedstorage.common.support.Colors.searchSyntaxParenthesis;
import static com.refinedmods.refinedstorage.common.support.Colors.textLight;

public class GridQuerySyntaxHighlighter {
    private final SyntaxHighlighter syntaxHighlighter;
    private final int defaultColor;

    private GridQuerySyntaxHighlighter(final int defaultColor,
                                       final int identifierColor,
                                       final int operatorColor,
                                       final int parenthesisColor,
                                       final int numberColor) {
        this.defaultColor = defaultColor;
        this.syntaxHighlighter = new SyntaxHighlighter(new SyntaxHighlighterColors(defaultColor)
            .setColor(TokenType.IDENTIFIER, identifierColor)
            .setColor(TokenType.UNARY_OP, operatorColor)
            .setColor(TokenType.BIN_OP, operatorColor)
            .setColor(TokenType.PAREN_OPEN, parenthesisColor)
            .setColor(TokenType.PAREN_CLOSE, parenthesisColor)
            .setColor(TokenType.INTEGER_NUMBER, numberColor)
            .setColor(TokenType.FLOATING_NUMBER, numberColor));
    }

    public static GridQuerySyntaxHighlighter forSearchField() {
        return new GridQuerySyntaxHighlighter(
            textLight,
            searchSyntaxIdentifier,
            searchSyntaxOperator,
            searchSyntaxParenthesis,
            searchSyntaxNumber
        );
    }

    public static GridQuerySyntaxHighlighter forFilters() {
        return new GridQuerySyntaxHighlighter(
            gridFilterQuery,
            gridFilterQuery,
            searchSyntaxOperator,
            searchSyntaxParenthesis,
            searchSyntaxNumber
        );
    }

    public Optional<List<SyntaxHighlightedCharacter>> highlightCharacters(final String text) {
        final Lexer lexer = new Lexer(new Source("Grid query syntax highlighting", text),
            LexerTokenMappings.DEFAULT_MAPPINGS);
        try {
            lexer.scan();
        } catch (LexerException e) {
            return Optional.empty();
        }
        return Optional.of(syntaxHighlighter.highlight(text, lexer.getTokens()));
    }

    public Component highlight(final String text) {
        return highlightCharacters(text)
            .<Component>map(GridQuerySyntaxHighlighter::toComponent)
            .orElseGet(() -> Component.literal(text).withColor(defaultColor));
    }

    public static MutableComponent toComponent(final List<SyntaxHighlightedCharacter> characters) {
        final MutableComponent result = Component.empty();
        for (final SyntaxHighlightedCharacter character : characters) {
            result.append(Component.literal(character.getCharacter()).withColor(character.getColor()));
        }
        return result;
    }
}
