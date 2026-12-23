package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsElementRenderer;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsViewport;
import com.refinedmods.refinedstorage.common.autocrafting.PatternSearch;
import com.refinedmods.refinedstorage.common.support.widget.History;
import com.refinedmods.refinedstorage.common.support.widget.SearchFieldWidget;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.PADDING;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.getSlotsHeight;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.renderItemSlots;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;

public class PatternsElementRenderer implements NetworkNodeDetailsElementRenderer<NetworkNodeDetailsElements.Patterns> {
    private static final List<String> SEARCH_FIELD_HISTORY = new ArrayList<>();

    private final NetworkNodeDetailsSearch<SearchFieldWidget> search = new NetworkNodeDetailsSearch<>(
        PatternsElementRenderer::createSearchField,
        createTranslation("gui", "network_monitor.details.patterns.search_help")
    );
    private NetworkNodeDetailsElements.@Nullable Patterns filteredElement;
    private String filteredQuery = "";
    private List<ItemStack> filteredPatterns = Collections.emptyList();

    private static SearchFieldWidget createSearchField(final int width) {
        final SearchFieldWidget searchField = new SearchFieldWidget(
            Minecraft.getInstance().font,
            0,
            0,
            width,
            new History(SEARCH_FIELD_HISTORY)
        );
        searchField.setAutoSelected(false);
        return searchField;
    }

    @Override
    public int getHeight(final NetworkNodeDetailsElements.Patterns element, final int width) {
        return NetworkNodeDetailsSearch.HEIGHT + getSlotsHeight(getFilteredPatterns(element).size()) + PADDING;
    }

    @Override
    public List<ClientTooltipComponent> render(final NetworkNodeDetailsElements.Patterns element,
                                               final GuiGraphicsExtractor graphics,
                                               final NetworkNodeDetailsViewport viewport,
                                               final int y,
                                               final int mouseX,
                                               final int mouseY) {
        search.renderBackground(graphics, viewport, y);
        return renderItemSlots(graphics, viewport.x(), y + NetworkNodeDetailsSearch.HEIGHT, mouseX, mouseY,
            getFilteredPatterns(element));
    }

    @Override
    public List<AbstractWidget> getWidgets(final int width) {
        return search.getWidgets(width);
    }

    @Override
    public void positionWidgets(final NetworkNodeDetailsViewport viewport, final int y) {
        search.position(viewport, y);
    }

    private List<ItemStack> getFilteredPatterns(final NetworkNodeDetailsElements.Patterns element) {
        final String query = PatternSearch.normalizeQuery(search.getValue());
        final Level level = Minecraft.getInstance().level;
        if (query.isEmpty() || level == null) {
            return element.patterns();
        }
        if (element != filteredElement || !query.equals(filteredQuery)) {
            filteredElement = element;
            filteredQuery = query;
            filteredPatterns = element.patterns()
                .stream()
                .filter(pattern -> !pattern.isEmpty() && PatternSearch.hasOutput(pattern, level, query))
                .toList();
        }
        return filteredPatterns;
    }
}
