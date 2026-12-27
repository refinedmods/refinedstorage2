package com.refinedmods.refinedstorage.common.storage.diskdrive;

import com.refinedmods.refinedstorage.common.api.RefinedStorageClientApi;
import com.refinedmods.refinedstorage.common.api.storage.StorageInfo;
import com.refinedmods.refinedstorage.common.api.storage.StorageType;
import com.refinedmods.refinedstorage.common.storage.AbstractStorageScreen;
import com.refinedmods.refinedstorage.common.storage.StorageTypes;
import com.refinedmods.refinedstorage.common.support.resource.FluidResource;
import com.refinedmods.refinedstorage.common.support.tooltip.SmallText;
import com.refinedmods.refinedstorage.common.support.widget.ProgressBarWidget;
import com.refinedmods.refinedstorage.common.support.widget.ScrollbarWidget;

import java.util.Map;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.support.Colors.textDark;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.format;

public class DiskDriveScreen extends AbstractStorageScreen<DiskDriveContainerMenu> {
    private static final Identifier TEXTURE = createIdentifier("textures/gui/disk_drive.png");
    private static final MutableComponent DISKS_TEXT = createTranslation("gui", "disk_drive.disks");

    private static final int INSET_X = 50;
    private static final int INSET_Y = 54;
    private static final int INSET_WIDTH = 105;
    private static final int INSET_HEIGHT = 70;
    private static final int SCROLLBAR_X = 156;
    private static final int PADDING = 3;
    private static final int PROGRESS_BAR_WIDTH = INSET_WIDTH - (PADDING * 2);
    private static final int PROGRESS_BAR_HEIGHT = 12;

    @Nullable
    private ScrollbarWidget scrollbar;

    public DiskDriveScreen(final DiskDriveContainerMenu menu, final Inventory playerInventory, final Component title) {
        super(menu, playerInventory, title, 176, 223);
        this.inventoryLabelY = 129;
    }

    @Override
    protected void init() {
        super.init();
        scrollbar = new ScrollbarWidget(
            leftPos + SCROLLBAR_X,
            topPos + INSET_Y,
            ScrollbarWidget.Type.NORMAL,
            INSET_HEIGHT
        );
        updateScrollbar();
        addWidget(scrollbar);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateScrollbar();
    }

    private void updateScrollbar() {
        if (scrollbar == null) {
            return;
        }
        final int overflowingHeight = getContentHeight() - INSET_HEIGHT;
        final int maxOffset = scrollbar.isSmoothScrolling()
            ? overflowingHeight
            : Math.ceilDiv(overflowingHeight, getEntryHeight());
        scrollbar.setMaxOffset(maxOffset);
        scrollbar.setEnabled(maxOffset > 0);
    }

    private int getContentHeight() {
        return PADDING + (menu.getStorageInfoPerType().size() * getEntryHeight());
    }

    private int getEntryHeight() {
        return getLineHeight() + PROGRESS_BAR_HEIGHT + PADDING;
    }

    private int getLineHeight() {
        return (int) (font.lineHeight * getScale()) + PADDING;
    }

    private static float getScale() {
        return SmallText.correctScale(SmallText.DEFAULT_SCALE);
    }

    private int getScrollOffsetInPixels() {
        if (scrollbar == null) {
            return 0;
        }
        final int offset = (int) scrollbar.getOffset();
        return scrollbar.isSmoothScrolling() ? offset : offset * getEntryHeight();
    }

    @Override
    protected Identifier getTexture() {
        return TEXTURE;
    }

    @Override
    public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY,
                                  final float partialTicks) {
        super.extractBackground(graphics, mouseX, mouseY, partialTicks);
        final int x = leftPos + INSET_X;
        final int y = topPos + INSET_Y;
        graphics.enableScissor(x, y, x + INSET_WIDTH, y + INSET_HEIGHT);
        renderStorageTypes(graphics, x + PADDING, y);
        graphics.disableScissor();
    }

    @Override
    public void extractContents(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY,
                                final float partialTicks) {
        super.extractContents(graphics, mouseX, mouseY, partialTicks);
        if (scrollbar != null) {
            scrollbar.extractRenderState(graphics, mouseX, mouseY, partialTicks);
        }
    }

    private void renderStorageTypes(final GuiGraphicsExtractor graphics, final int x, final int insetY) {
        final int entryHeight = getEntryHeight();
        int y = insetY + PADDING - getScrollOffsetInPixels();
        for (final Map.Entry<StorageType, StorageInfo> entry : menu.getStorageInfoPerType().entrySet()) {
            if (y >= insetY + INSET_HEIGHT) {
                break;
            }
            if (y + entryHeight > insetY) {
                renderStorageType(graphics, entry.getKey(), entry.getValue(), x, y);
            }
            y += entryHeight;
        }
    }

    private void renderStorageType(final GuiGraphicsExtractor graphics,
                                   final StorageType type,
                                   final StorageInfo info,
                                   final int x,
                                   final int y) {
        final float scale = getScale();
        SmallText.render(graphics, font, type.getName().getVisualOrderText(), x, y, textDark, false, scale);
        final double progress = getProgress(info);
        final Component storedText = createStoredText(type, info, progress);
        SmallText.render(graphics, font, storedText.getVisualOrderText(),
            x + PROGRESS_BAR_WIDTH - (int) (font.width(storedText) * scale), y, textDark, false, scale);
        ProgressBarWidget.renderHorizontal(graphics, x, y + getLineHeight(), PROGRESS_BAR_WIDTH,
            PROGRESS_BAR_HEIGHT, progress);
    }

    @Override
    protected void extractLabels(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);
        graphics.text(font, DISKS_TEXT, 7, 42, textDark, false);
    }

    @Override
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        return (scrollbar != null && scrollbar.mouseClicked(event, doubleClick))
            || super.mouseClicked(event, doubleClick);
    }

    @Override
    public void mouseMoved(final double mouseX, final double mouseY) {
        if (scrollbar != null) {
            scrollbar.mouseMoved(mouseX, mouseY);
        }
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean mouseReleased(final MouseButtonEvent event) {
        return (scrollbar != null && scrollbar.mouseReleased(event))
            || super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX,
                                 final double scrollY) {
        final boolean didScrollbar = scrollbar != null
            && isOverStorageTypes(scrollbar, mouseX, mouseY)
            && scrollbar.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        return didScrollbar || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private boolean isOverStorageTypes(final ScrollbarWidget theScrollbar, final double mouseX, final double mouseY) {
        final int x = leftPos + INSET_X;
        final int y = topPos + INSET_Y;
        return mouseX >= x && mouseX < theScrollbar.getRight()
            && mouseY >= y && mouseY < y + INSET_HEIGHT;
    }

    private static double getProgress(final StorageInfo info) {
        if (info.capacity() <= 0) {
            return 0;
        }
        return Math.min(1, (double) info.stored() / (double) info.capacity());
    }

    private static Component createStoredText(final StorageType type, final StorageInfo info, final double progress) {
        final Component stored = Component.literal(formatAmount(type, info.stored()));
        if (info.capacity() <= 0) {
            return createTranslation("misc", "stored", stored).withColor(textDark);
        }
        return createTranslation(
            "misc",
            "stored_with_capacity",
            stored,
            Component.literal(formatAmount(type, info.capacity())),
            Component.literal(String.valueOf((int) (progress * 100D)))
        ).withColor(textDark);
    }

    private static String formatAmount(final StorageType type, final long amount) {
        if (type == StorageTypes.FLUID) {
            return RefinedStorageClientApi.INSTANCE.getResourceRendering(FluidResource.class).formatAmount(amount);
        }
        return format(amount);
    }
}
