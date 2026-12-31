package com.refinedmods.refinedstorage.common.grid.screen;

import com.refinedmods.refinedstorage.common.grid.GridSearchField;
import com.refinedmods.refinedstorage.common.support.widget.History;
import com.refinedmods.refinedstorage.common.support.widget.SearchFieldWidget;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

import static com.refinedmods.refinedstorage.common.support.Colors.textError;
import static com.refinedmods.refinedstorage.common.support.Colors.textLight;

public class GridSearchFieldWidget extends SearchFieldWidget implements GridSearchField {
    private final Set<Consumer<String>> listeners = new HashSet<>();
    private final GridQuerySyntaxHighlighter syntaxHighlighter = GridQuerySyntaxHighlighter.forSearchField();
    private boolean valid = true;

    public GridSearchFieldWidget(final Font textRenderer, final int x, final int y, final int width,
                                 final History history) {
        super(textRenderer, x, y, width, history);
        addFormatter((text, offset) -> format(text, offset).getVisualOrderText());
        setResponder(text -> listeners.forEach(l -> l.accept(text)));
    }

    private Component format(final String text, final int offset) {
        if (!valid) {
            return invalidText(text);
        }
        final String actualText = getValue();
        final int endIndex = Math.min(actualText.length(), offset + text.length());
        return syntaxHighlighter.highlightCharacters(actualText)
            .map(characters -> characters.subList(offset, endIndex))
            .<Component>map(GridQuerySyntaxHighlighter::toComponent)
            .orElseGet(() -> invalidText(text));
    }

    private Component invalidText(final String text) {
        return Component.literal(text).withColor(textError);
    }

    @Override
    public void addListener(final Consumer<String> listener) {
        listeners.add(listener);
    }

    @Override
    public void setValid(final boolean valid) {
        this.valid = valid;
        setTextColor(valid ? textLight : textError);
    }
}
