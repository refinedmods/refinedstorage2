package com.refinedmods.refinedstorage.query.lexer;

import java.util.EnumMap;
import java.util.Map;

public class SyntaxHighlighterColors {
    private final Map<TokenType, Integer> colors = new EnumMap<>(TokenType.class);
    private final int defaultColor;

    public SyntaxHighlighterColors(final int defaultColor) {
        this.defaultColor = defaultColor;
    }

    public SyntaxHighlighterColors setColor(final TokenType type, final int color) {
        colors.put(type, color);
        return this;
    }

    public int getColor(final TokenType type) {
        return colors.getOrDefault(type, defaultColor);
    }

    public int getDefaultColor() {
        return defaultColor;
    }
}
