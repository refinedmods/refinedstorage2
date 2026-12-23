package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.resource.repository.ResourceRepository;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.grid.view.GridResource;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsElementRenderer;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsViewport;
import com.refinedmods.refinedstorage.common.grid.query.GridQueryParser;
import com.refinedmods.refinedstorage.common.grid.query.GridQueryParserException;
import com.refinedmods.refinedstorage.common.grid.screen.GridSearchFieldWidget;
import com.refinedmods.refinedstorage.common.grid.view.ItemGridResource;
import com.refinedmods.refinedstorage.common.support.ResourceSlotRendering;
import com.refinedmods.refinedstorage.common.support.tooltip.SmallTextClientTooltipComponent;
import com.refinedmods.refinedstorage.common.support.widget.History;
import com.refinedmods.refinedstorage.common.util.ClientPlatformUtil;
import com.refinedmods.refinedstorage.query.lexer.LexerTokenMappings;
import com.refinedmods.refinedstorage.query.lexer.SyntaxHighlighter;
import com.refinedmods.refinedstorage.query.lexer.SyntaxHighlighterColors;
import com.refinedmods.refinedstorage.query.parser.ParserOperatorMappings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.COLUMNS;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.SLOT_SIZE;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.getSlotX;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.getSlotY;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.getSlotsHeight;
import static com.refinedmods.refinedstorage.common.networking.NetworkNodeDetailsRendering.isHoveringSlot;
import static com.refinedmods.refinedstorage.common.support.Sprites.SLOT;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;
import static net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED;

public class StorageContentsElementRenderer
    implements NetworkNodeDetailsElementRenderer<NetworkNodeDetailsElements.StorageContents> {
    private static final GridQueryParser QUERY_PARSER = new GridQueryParser(
        LexerTokenMappings.DEFAULT_MAPPINGS,
        ParserOperatorMappings.DEFAULT_MAPPINGS
    );
    private static final List<String> SEARCH_FIELD_HISTORY = new ArrayList<>();
    private static final Component SEARCH_HELP = createTranslation("gui", "grid.search_help")
        .append("\n")
        .append(createTranslation("gui", "grid.search_help.mod_search").withStyle(ChatFormatting.GRAY))
        .append("\n")
        .append(createTranslation("gui", "grid.search_help.tag_search").withStyle(ChatFormatting.GRAY))
        .append("\n")
        .append(createTranslation("gui", "grid.search_help.tooltip_search").withStyle(ChatFormatting.GRAY));

    private final NetworkNodeDetailsSearch<GridSearchFieldWidget> search =
        new NetworkNodeDetailsSearch<>(this::createSearchField, SEARCH_HELP);
    private final Supplier<@Nullable ResourceRepository<GridResource>> repositoryProvider;
    @Nullable
    private ResourceRepository<GridResource> repository;

    public StorageContentsElementRenderer(
        final Supplier<@Nullable ResourceRepository<GridResource>> repositoryProvider
    ) {
        this.repositoryProvider = repositoryProvider;
    }

    private GridSearchFieldWidget createSearchField(final int width) {
        final GridSearchFieldWidget searchField = new GridSearchFieldWidget(
            Minecraft.getInstance().font,
            0,
            0,
            width,
            new SyntaxHighlighter(SyntaxHighlighterColors.DEFAULT_COLORS),
            new History(SEARCH_FIELD_HISTORY)
        );
        searchField.addListener(this::onSearchTextChanged);
        searchField.setAutoSelected(false);
        return searchField;
    }

    @Nullable
    private ResourceRepository<GridResource> getRepository() {
        final ResourceRepository<GridResource> currentRepository = repositoryProvider.get();
        if (currentRepository != repository) {
            repository = currentRepository;
            onSearchTextChanged(search.getValue());
        }
        return repository;
    }

    @Override
    public int getHeight(final NetworkNodeDetailsElements.StorageContents element, final int width) {
        final ResourceRepository<GridResource> currentRepository = getRepository();
        final int size = currentRepository == null ? 0 : currentRepository.getViewList().size();
        return NetworkNodeDetailsSearch.HEIGHT + getSlotsHeight(size);
    }

    @Override
    public List<ClientTooltipComponent> render(final NetworkNodeDetailsElements.StorageContents element,
                                               final GuiGraphicsExtractor graphics,
                                               final NetworkNodeDetailsViewport viewport,
                                               final int y,
                                               final int mouseX,
                                               final int mouseY) {
        search.renderBackground(graphics, viewport, y);
        final ResourceRepository<GridResource> currentRepository = getRepository();
        if (currentRepository == null) {
            return Collections.emptyList();
        }
        return renderContents(graphics, viewport, y + NetworkNodeDetailsSearch.HEIGHT, mouseX, mouseY,
            currentRepository);
    }

    @Override
    public List<AbstractWidget> getWidgets(final int width) {
        return search.getWidgets(width);
    }

    @Override
    public void positionWidgets(final NetworkNodeDetailsViewport viewport, final int y) {
        search.position(viewport, y);
    }

    private void onSearchTextChanged(final String text) {
        if (repository == null) {
            return;
        }
        try {
            repository.setFilterAndSort(QUERY_PARSER.parse(text));
            setValid(true);
        } catch (final GridQueryParserException e) {
            repository.setFilterAndSort((_, _) -> false);
            setValid(false);
        }
    }

    private void setValid(final boolean valid) {
        final GridSearchFieldWidget searchField = search.getField();
        if (searchField != null) {
            searchField.setValid(valid);
        }
    }

    private static List<ClientTooltipComponent> renderContents(final GuiGraphicsExtractor graphics,
                                                               final NetworkNodeDetailsViewport viewport,
                                                               final int y,
                                                               final int mouseX,
                                                               final int mouseY,
                                                               final ResourceRepository<GridResource> repository) {
        final List<GridResource> resources = repository.getViewList();
        GridResource hovering = null;
        for (int i = getFirstVisibleIndex(y, viewport.top()); i < resources.size(); ++i) {
            final int slotY = getSlotY(y, i);
            if (slotY >= viewport.bottom()) {
                break;
            }
            final GridResource resource = resources.get(i);
            final int slotX = getSlotX(viewport.x(), i);
            graphics.blitSprite(GUI_TEXTURED, SLOT, slotX, slotY, SLOT_SIZE, SLOT_SIZE);
            final boolean hover = isHoveringSlot(slotX, slotY, mouseX, mouseY);
            renderSlotContents(graphics, slotX + 1, slotY + 1, resource, repository, hover);
            if (hover) {
                hovering = resource;
            }
        }
        return hovering != null ? getTooltip(hovering, repository, graphics, mouseX) : Collections.emptyList();
    }

    private static int getFirstVisibleIndex(final int y, final int visibleY) {
        final int hiddenRows = Math.max(0, Math.floorDiv(visibleY - y, SLOT_SIZE));
        return hiddenRows * COLUMNS;
    }

    private static void renderSlotContents(final GuiGraphicsExtractor graphics,
                                           final int x,
                                           final int y,
                                           final GridResource resource,
                                           final ResourceRepository<GridResource> repository,
                                           final boolean interact) {
        if (interact) {
            ClientPlatformUtil.renderSlotHighlightBack(graphics, x, y);
        }
        resource.render(graphics, x, y);
        final boolean large = Minecraft.getInstance().isEnforceUnicode()
            || Platform.INSTANCE.getConfig().getGrid().isLargeFont();
        ResourceSlotRendering.renderAmount(graphics, x, y, resource.getDisplayedAmount(repository), 0xFFFFFFFF, large);
        if (interact) {
            ClientPlatformUtil.renderSlotHighlightFront(graphics, x, y);
        }
    }

    private static List<ClientTooltipComponent> getTooltip(final GridResource resource,
                                                           final ResourceRepository<GridResource> repository,
                                                           final GuiGraphicsExtractor graphics,
                                                           final int mouseX) {
        final ItemStack stackContext = resource instanceof ItemGridResource itemResource
            ? itemResource.getItemStack()
            : ItemStack.EMPTY;
        final List<ClientTooltipComponent> lines = Platform.INSTANCE.processTooltipComponents(
            stackContext,
            graphics,
            mouseX,
            resource.getTooltipImage(),
            resource.getTooltip()
        );
        lines.add(new SmallTextClientTooltipComponent(
            createTranslation("misc", "total", resource.getAmountInTooltip(repository))
                .withStyle(ChatFormatting.GRAY)
        ));
        return lines;
    }
}
