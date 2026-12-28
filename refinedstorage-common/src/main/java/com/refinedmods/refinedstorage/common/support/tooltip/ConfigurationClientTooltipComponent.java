package com.refinedmods.refinedstorage.common.support.tooltip;

import com.refinedmods.refinedstorage.api.resource.ResourceAmount;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.common.api.RefinedStorageClientApi;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceRendering;
import com.refinedmods.refinedstorage.common.support.ResourceSlotRendering;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import static com.refinedmods.refinedstorage.common.support.Colors.textSecondary;

public class ConfigurationClientTooltipComponent implements ClientTooltipComponent {
    private static final int TEXT_HEIGHT = 10;
    private static final int SLOT_SIZE = 18;
    private static final int COLUMNS = 9;

    private final List<ConfigurationTooltipLine> lines;

    private ConfigurationClientTooltipComponent(final List<ConfigurationTooltipLine> lines) {
        this.lines = lines;
    }

    public static ClientTooltipComponent create(final ConfigurationTooltipComponent component) {
        final List<ClientTooltipComponent> children = new ArrayList<>();
        children.add(new ConfigurationClientTooltipComponent(createLines(component)));
        if (component.helpText() != null) {
            children.add(HelpClientTooltipComponent.create(component.helpText()));
        }
        return new CompositeClientTooltipComponent(children);
    }

    private static List<ConfigurationTooltipLine> createLines(final ConfigurationTooltipComponent component) {
        final ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return Collections.emptyList();
        }
        return component.createLines(level.registryAccess());
    }

    @Override
    public int getHeight(final Font font) {
        return lines.stream().mapToInt(ConfigurationClientTooltipComponent::getHeight).sum();
    }

    private static int getHeight(final ConfigurationTooltipLine line) {
        return switch (line) {
            case ConfigurationTooltipLine.Text _ -> TEXT_HEIGHT;
            case ConfigurationTooltipLine.Resources resources ->
                TEXT_HEIGHT + getSlotsHeight(resources.resources().size());
            case ConfigurationTooltipLine.ResourceAmounts resources ->
                TEXT_HEIGHT + getSlotsHeight(resources.resources().size());
            case ConfigurationTooltipLine.Items items -> TEXT_HEIGHT + getSlotsHeight(items.items().size());
        };
    }

    private static int getSlotsHeight(final int slots) {
        return Math.ceilDiv(slots, COLUMNS) * SLOT_SIZE;
    }

    @Override
    public int getWidth(final Font font) {
        return lines.stream().mapToInt(line -> getWidth(font, line)).max().orElse(0);
    }

    private static int getWidth(final Font font, final ConfigurationTooltipLine line) {
        return switch (line) {
            case ConfigurationTooltipLine.Text text -> font.width(text.text());
            case ConfigurationTooltipLine.Resources resources ->
                Math.max(font.width(resources.title()), getSlotsWidth(resources.resources().size()));
            case ConfigurationTooltipLine.ResourceAmounts resources ->
                Math.max(font.width(resources.title()), getSlotsWidth(resources.resources().size()));
            case ConfigurationTooltipLine.Items items ->
                Math.max(font.width(items.title()), getSlotsWidth(items.items().size()));
        };
    }

    private static int getSlotsWidth(final int slots) {
        return Math.min(slots, COLUMNS) * SLOT_SIZE;
    }

    @Override
    public void extractImage(final Font font, final int x, final int y, final int w, final int h,
                             final GuiGraphicsExtractor graphics) {
        int yy = y;
        for (final ConfigurationTooltipLine line : lines) {
            switch (line) {
                case ConfigurationTooltipLine.Text text -> renderText(font, x, yy, graphics, text.text());
                case ConfigurationTooltipLine.Resources resources -> {
                    renderText(font, x, yy, graphics, resources.title());
                    renderResources(x, yy + TEXT_HEIGHT, graphics, resources.resources());
                }
                case ConfigurationTooltipLine.ResourceAmounts resources -> {
                    renderText(font, x, yy, graphics, resources.title());
                    renderResourceAmounts(x, yy + TEXT_HEIGHT, graphics, resources.resources());
                }
                case ConfigurationTooltipLine.Items items -> {
                    renderText(font, x, yy, graphics, items.title());
                    renderItems(font, x, yy + TEXT_HEIGHT, graphics, items.items());
                }
            }
            yy += getHeight(line);
        }
    }

    private static void renderText(final Font font,
                                   final int x,
                                   final int y,
                                   final GuiGraphicsExtractor graphics,
                                   final Component text) {
        graphics.text(font, text, x, y, textSecondary);
    }

    private static void renderResources(final int x,
                                        final int y,
                                        final GuiGraphicsExtractor graphics,
                                        final List<ResourceKey> resources) {
        for (int i = 0; i < resources.size(); ++i) {
            final ResourceKey resource = resources.get(i);
            RefinedStorageClientApi.INSTANCE.getResourceRendering(resource.getClass())
                .render(resource, graphics, getSlotX(x, i), getSlotY(y, i));
        }
    }

    private static void renderResourceAmounts(final int x,
                                              final int y,
                                              final GuiGraphicsExtractor graphics,
                                              final List<ResourceAmount> resources) {
        for (int i = 0; i < resources.size(); ++i) {
            final ResourceAmount resourceAmount = resources.get(i);
            final ResourceRendering rendering = RefinedStorageClientApi.INSTANCE.getResourceRendering(
                resourceAmount.resource().getClass()
            );
            final int slotX = getSlotX(x, i);
            final int slotY = getSlotY(y, i);
            rendering.render(resourceAmount.resource(), graphics, slotX, slotY);
            ResourceSlotRendering.renderAmount(graphics, slotX, slotY, resourceAmount.amount(), rendering);
        }
    }

    private static void renderItems(final Font font,
                                    final int x,
                                    final int y,
                                    final GuiGraphicsExtractor graphics,
                                    final List<ItemStack> items) {
        for (int i = 0; i < items.size(); ++i) {
            final ItemStack stack = items.get(i);
            graphics.item(stack, getSlotX(x, i), getSlotY(y, i));
            graphics.itemDecorations(font, stack, getSlotX(x, i), getSlotY(y, i));
        }
    }

    private static int getSlotX(final int x, final int index) {
        return x + (index % COLUMNS) * SLOT_SIZE;
    }

    private static int getSlotY(final int y, final int index) {
        return y + (index / COLUMNS) * SLOT_SIZE;
    }
}
