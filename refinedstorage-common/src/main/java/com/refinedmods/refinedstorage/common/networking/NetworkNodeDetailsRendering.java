package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.RefinedStorageClientApi;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
import com.refinedmods.refinedstorage.common.support.tooltip.SmallText;
import com.refinedmods.refinedstorage.common.util.ClientPlatformUtil;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.support.Colors.TEXT_DARK;
import static com.refinedmods.refinedstorage.common.support.Sprites.SLOT;
import static net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED;

final class NetworkNodeDetailsRendering {
    static final int PADDING = 4;
    static final int COLUMNS = 9;
    static final int SLOT_SIZE = 18;

    private NetworkNodeDetailsRendering() {
    }

    static float getTextScale() {
        return SmallText.correctScale(SmallText.DEFAULT_SCALE);
    }

    static int getLineHeight() {
        return (int) (Minecraft.getInstance().font.lineHeight * getTextScale()) + PADDING;
    }

    static void renderLine(final GuiGraphicsExtractor graphics, final int x, final int y, final Component text) {
        SmallText.render(graphics, Minecraft.getInstance().font, text.getVisualOrderText(), x + PADDING, y,
            TEXT_DARK, false, getTextScale());
    }

    static void renderRightAlignedLine(final GuiGraphicsExtractor graphics,
                                       final int x,
                                       final int y,
                                       final int width,
                                       final Component text) {
        final Font font = Minecraft.getInstance().font;
        final float scale = getTextScale();
        SmallText.render(graphics, font, text.getVisualOrderText(),
            x + width - PADDING - (int) (font.width(text) * scale), y, TEXT_DARK, false, scale);
    }

    static int getSlotsHeight(final int slots) {
        return (int) Math.ceil((float) slots / (float) COLUMNS) * SLOT_SIZE;
    }

    static int getSlotX(final int x, final int index) {
        return x + (index % COLUMNS) * SLOT_SIZE;
    }

    static int getSlotY(final int y, final int index) {
        return y + (index / COLUMNS) * SLOT_SIZE;
    }

    static boolean isHoveringSlot(final int slotX, final int slotY, final int mouseX, final int mouseY) {
        return mouseX >= slotX && mouseY >= slotY && mouseX <= slotX + 16 && mouseY <= slotY + 16;
    }

    static List<ClientTooltipComponent> renderResourceSlots(final GuiGraphicsExtractor graphics,
                                                            final int x,
                                                            final int y,
                                                            final int mouseX,
                                                            final int mouseY,
                                                            final List<Optional<ResourceKey>> resources) {
        ResourceKey hovering = null;
        for (int i = 0; i < resources.size(); ++i) {
            final int slotX = getSlotX(x, i);
            final int slotY = getSlotY(y, i);
            graphics.blitSprite(GUI_TEXTURED, SLOT, slotX, slotY, SLOT_SIZE, SLOT_SIZE);
            final ResourceKey resource = resources.get(i).orElse(null);
            if (resource == null) {
                continue;
            }
            final boolean hover = isHoveringSlot(slotX, slotY, mouseX, mouseY);
            if (hover) {
                ClientPlatformUtil.renderSlotHighlightBack(graphics, slotX + 1, slotY + 1);
                hovering = resource;
            }
            RefinedStorageClientApi.INSTANCE.getResourceRendering(resource.getClass())
                .render(resource, graphics, slotX + 1, slotY + 1);
            if (hover) {
                ClientPlatformUtil.renderSlotHighlightFront(graphics, slotX + 1, slotY + 1);
            }
        }
        return getResourceTooltip(hovering, graphics, mouseX);
    }

    private static List<ClientTooltipComponent> getResourceTooltip(@Nullable final ResourceKey resource,
                                                                   final GuiGraphicsExtractor graphics,
                                                                   final int mouseX) {
        if (resource == null) {
            return Collections.emptyList();
        }
        final ItemStack stackContext = resource instanceof ItemResource itemResource
            ? itemResource.toItemStack()
            : ItemStack.EMPTY;
        return Platform.INSTANCE.processTooltipComponents(
            stackContext,
            graphics,
            mouseX,
            Optional.empty(),
            RefinedStorageClientApi.INSTANCE.getResourceRendering(resource.getClass()).getTooltip(resource)
        );
    }

    static List<ClientTooltipComponent> renderItemSlots(final GuiGraphicsExtractor graphics,
                                                        final int x,
                                                        final int y,
                                                        final int mouseX,
                                                        final int mouseY,
                                                        final List<ItemStack> items) {
        final Font font = Minecraft.getInstance().font;
        ItemStack hovering = null;
        for (int i = 0; i < items.size(); ++i) {
            final int slotX = getSlotX(x, i);
            final int slotY = getSlotY(y, i);
            graphics.blitSprite(GUI_TEXTURED, SLOT, slotX, slotY, SLOT_SIZE, SLOT_SIZE);
            final ItemStack stack = items.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            final boolean hover = isHoveringSlot(slotX, slotY, mouseX, mouseY);
            if (hover) {
                ClientPlatformUtil.renderSlotHighlightBack(graphics, slotX + 1, slotY + 1);
                hovering = stack;
            }
            graphics.item(stack, slotX + 1, slotY + 1);
            graphics.itemDecorations(font, stack, slotX + 1, slotY + 1);
            if (hover) {
                ClientPlatformUtil.renderSlotHighlightFront(graphics, slotX + 1, slotY + 1);
            }
        }
        return getItemTooltip(hovering, graphics, mouseX);
    }

    private static List<ClientTooltipComponent> getItemTooltip(@Nullable final ItemStack stack,
                                                               final GuiGraphicsExtractor graphics,
                                                               final int mouseX) {
        if (stack == null) {
            return Collections.emptyList();
        }
        return Platform.INSTANCE.processTooltipComponents(
            stack,
            graphics,
            mouseX,
            stack.getTooltipImage(),
            Screen.getTooltipFromItem(Minecraft.getInstance(), stack)
        );
    }
}
