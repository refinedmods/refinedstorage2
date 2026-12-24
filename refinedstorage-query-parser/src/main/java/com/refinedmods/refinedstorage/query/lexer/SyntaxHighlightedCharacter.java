package com.refinedmods.refinedstorage.query.lexer;

public class SyntaxHighlightedCharacter {
    private final String character;
    private int color;

    public SyntaxHighlightedCharacter(final String text, final int color) {
        this.character = text;
        this.color = color;
    }

    public String getCharacter() {
        return character;
    }

    public int getColor() {
        return color;
    }

    public void setColor(final int color) {
        this.color = color;
    }
}
