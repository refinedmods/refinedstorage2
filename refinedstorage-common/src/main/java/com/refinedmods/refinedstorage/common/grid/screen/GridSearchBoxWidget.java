package com.refinedmods.refinedstorage.common.grid.screen;

import com.refinedmods.refinedstorage.common.grid.GridSearchBox;
import com.refinedmods.refinedstorage.common.support.widget.History;
import com.refinedmods.refinedstorage.common.support.widget.SearchFieldWidget;
import com.refinedmods.refinedstorage.query.lexer.Lexer;
import com.refinedmods.refinedstorage.query.lexer.LexerException;
import com.refinedmods.refinedstorage.query.lexer.LexerTokenMappings;
import com.refinedmods.refinedstorage.query.lexer.Source;
import com.refinedmods.refinedstorage.query.lexer.SyntaxHighlightedCharacter;
import com.refinedmods.refinedstorage.query.lexer.SyntaxHighlighter;
import com.refinedmods.refinedstorage.query.lexer.SyntaxHighlighterColors;
import com.refinedmods.refinedstorage.query.lexer.TokenType;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import static com.refinedmods.refinedstorage.common.support.Colors.searchSyntaxIdentifier;
import static com.refinedmods.refinedstorage.common.support.Colors.searchSyntaxNumber;
import static com.refinedmods.refinedstorage.common.support.Colors.searchSyntaxOperator;
import static com.refinedmods.refinedstorage.common.support.Colors.searchSyntaxParenthesis;
import static com.refinedmods.refinedstorage.common.support.Colors.textError;
import static com.refinedmods.refinedstorage.common.support.Colors.textLight;

class GridSearchBoxWidget extends SearchFieldWidget implements GridSearchBox {
    private final Set<Consumer<String>> listeners = new HashSet<>();
    private final SyntaxHighlighter syntaxHighlighter = createSyntaxHighlighter();
    private boolean valid = true;

    GridSearchBoxWidget(final Font textRenderer,
                        final int x,
                        final int y,
                        final int width,
                        final History history) {
        super(textRenderer, x, y, width, history);
        setFormatter((text, offset) -> format(text, offset).getVisualOrderText());
        setResponder(text -> listeners.forEach(l -> l.accept(text)));
    }

    private Component format(final String text, final int offset) {
        final String actualText = getValue();
        final int startIndex = offset;
        final int endIndex = Math.min(actualText.length(), offset + text.length());
        if (!valid) {
            return invalidText(text);
        }
        final Lexer lexer = createLexer(actualText);
        try {
            lexer.scan();
        } catch (LexerException e) {
            return invalidText(text);
        }
        final List<SyntaxHighlightedCharacter> characters = syntaxHighlighter.highlight(actualText, lexer.getTokens());
        if (startIndex == 0 && endIndex == actualText.length()) {
            return toComponent(characters);
        }
        return toComponent(characters.subList(startIndex, endIndex));
    }

    private Component invalidText(final String text) {
        return Component.literal(text).withColor(textError);
    }

    private MutableComponent toComponent(final List<SyntaxHighlightedCharacter> characters) {
        final MutableComponent finalComponent = Component.empty().copy();
        for (final SyntaxHighlightedCharacter character : characters) {
            finalComponent.append(toComponent(character));
        }
        return finalComponent;
    }

    private Component toComponent(final SyntaxHighlightedCharacter character) {
        return Component.literal(character.getCharacter()).withColor(character.getColor());
    }

    private static SyntaxHighlighter createSyntaxHighlighter() {
        return new SyntaxHighlighter(new SyntaxHighlighterColors(textLight)
            .setColor(TokenType.IDENTIFIER, searchSyntaxIdentifier)
            .setColor(TokenType.UNARY_OP, searchSyntaxOperator)
            .setColor(TokenType.BIN_OP, searchSyntaxOperator)
            .setColor(TokenType.PAREN_OPEN, searchSyntaxParenthesis)
            .setColor(TokenType.PAREN_CLOSE, searchSyntaxParenthesis)
            .setColor(TokenType.INTEGER_NUMBER, searchSyntaxNumber)
            .setColor(TokenType.FLOATING_NUMBER, searchSyntaxNumber));
    }

    private Lexer createLexer(final String text) {
        return new Lexer(new Source("Grid search box syntax highlighting", text), LexerTokenMappings.DEFAULT_MAPPINGS);
    }

    @Override
    public void addListener(final Consumer<String> listener) {
        this.listeners.add(listener);
    }

    @Override
    public void setValid(final boolean valid) {
        this.valid = valid;
        setTextColor(valid ? textLight : textError);
    }
}
