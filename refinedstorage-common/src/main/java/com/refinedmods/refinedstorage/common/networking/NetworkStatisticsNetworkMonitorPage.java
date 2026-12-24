package com.refinedmods.refinedstorage.common.networking;

import com.refinedmods.refinedstorage.common.api.networking.NetworkMonitorPage;
import com.refinedmods.refinedstorage.common.api.networking.NetworkNodeDetailsViewport;
import com.refinedmods.refinedstorage.common.api.storage.StorageType;
import com.refinedmods.refinedstorage.common.support.tooltip.SmallText;
import com.refinedmods.refinedstorage.common.support.widget.ProgressBarWidget;

import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.support.Colors.TEXT_DARK;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createStoredWithCapacityTranslation;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.format;

public class NetworkStatisticsNetworkMonitorPage implements NetworkMonitorPage {
    private static final Component NAME = createTranslation("gui", "network_monitor.network");
    private static final Component ENERGY = createTranslation("gui", "network_monitor.network.energy");
    private static final Component STORAGE_DISKS_AND_BLOCKS = createTranslation("gui",
        "network_monitor.network.storage_disks_and_blocks");
    private static final int PADDING = 4;
    private static final int TOP_PADDING = 5;
    private static final int PROGRESS_BAR_HEIGHT = 16;

    private final Supplier<@Nullable NetworkMonitorNetworkStatistics> networkStatisticsSupplier;

    public NetworkStatisticsNetworkMonitorPage(
        final Supplier<@Nullable NetworkMonitorNetworkStatistics> networkStatisticsSupplier
    ) {
        this.networkStatisticsSupplier = networkStatisticsSupplier;
    }

    @Override
    public Component getName() {
        return NAME;
    }

    @Override
    public int getHeight(final int width) {
        final NetworkMonitorNetworkStatistics networkStatistics = networkStatisticsSupplier.get();
        if (networkStatistics == null) {
            return 0;
        }
        final int lineHeight = getLineHeight();
        final int energyHeight = lineHeight * 3 + PROGRESS_BAR_HEIGHT + PADDING;
        final int devicesHeight = lineHeight * 2;
        final int storageStatisticHeight = lineHeight + PROGRESS_BAR_HEIGHT + PADDING;
        final int storageStatisticsHeight = storageStatisticHeight * networkStatistics.storageStatistics().size()
            - PADDING;
        return TOP_PADDING + energyHeight + devicesHeight + lineHeight + storageStatisticsHeight;
    }

    @Override
    public void render(final GuiGraphicsExtractor graphics, final NetworkNodeDetailsViewport viewport, final int y,
                       final int mouseX, final int mouseY) {
        final NetworkMonitorNetworkStatistics networkStatistics = networkStatisticsSupplier.get();
        if (networkStatistics == null) {
            return;
        }
        final Font font = Minecraft.getInstance().font;
        final float scale = getScale();
        final int lineHeight = getLineHeight();
        final int x = viewport.x();
        int currentY = y + TOP_PADDING;
        currentY = renderEnergyUsageAndStored(graphics, font, x, networkStatistics, currentY, scale, lineHeight);
        currentY = renderAmountOfDevices(graphics, font, x, networkStatistics, currentY, scale, lineHeight);
        currentY += lineHeight;
        renderStorageStatistics(graphics, font, viewport, currentY, scale, lineHeight, networkStatistics);
    }

    private static float getScale() {
        return SmallText.correctScale(SmallText.DEFAULT_SCALE);
    }

    private static int getLineHeight() {
        return (int) (Minecraft.getInstance().font.lineHeight * getScale()) + PADDING;
    }

    private static int renderEnergyUsageAndStored(final GuiGraphicsExtractor graphics, final Font font, final int x,
                                                  final NetworkMonitorNetworkStatistics networkStatistics,
                                                  final int startY, final float scale, final int lineHeight) {
        int y = startY;
        SmallText.render(graphics, font, ENERGY.getVisualOrderText(), x + 4, y, TEXT_DARK, false, scale);
        y += lineHeight;
        final Component storedAndCapacity = createStoredWithCapacityTranslation(
            networkStatistics.energyStored(), networkStatistics.energyCapacity(), networkStatistics.energyPct(),
            TEXT_DARK
        ).withColor(TEXT_DARK);
        final Component energyUsage = createTranslation("gui", "network_monitor.network.energy.usage_per_tick",
            format(networkStatistics.energyUsage()));
        SmallText.render(graphics, font, storedAndCapacity.getVisualOrderText(), x + 4 + 4, y, TEXT_DARK,
            false, scale);
        y += lineHeight;
        SmallText.render(graphics, font, energyUsage.getVisualOrderText(), x + 4 + 4, y, TEXT_DARK, false, scale);
        y += lineHeight;
        ProgressBarWidget.renderHorizontal(graphics, x + 4 + 4, y, 150, PROGRESS_BAR_HEIGHT,
            networkStatistics.energyPct());
        y += PROGRESS_BAR_HEIGHT + PADDING;
        return y;
    }

    private static int renderAmountOfDevices(final GuiGraphicsExtractor graphics, final Font font, final int x,
                                             final NetworkMonitorNetworkStatistics networkStatistics,
                                             final int startY, final float scale, final int lineHeight) {
        final Component text = createTranslation("gui", "network_monitor.network.energy.amount_of_devices",
            format(networkStatistics.amountOfDevices()));
        SmallText.render(graphics, font, text.getVisualOrderText(), x + 4 + 4, startY, TEXT_DARK, false, scale);
        return startY + lineHeight;
    }

    private static void renderStorageStatistics(final GuiGraphicsExtractor graphics, final Font font,
                                                final NetworkNodeDetailsViewport viewport,
                                                final int startY, final float scale, final int lineHeight,
                                                final NetworkMonitorNetworkStatistics networkStatistics) {
        int y = startY;
        SmallText.render(graphics, font, STORAGE_DISKS_AND_BLOCKS.getVisualOrderText(), viewport.x() + 4, y,
            TEXT_DARK, false, scale);
        y += lineHeight;
        final int storageStatisticHeight = lineHeight + PROGRESS_BAR_HEIGHT + PADDING;
        for (final NetworkMonitorNetworkStatistics.StorageStatistics storage : networkStatistics.storageStatistics()) {
            if (y >= viewport.bottom()) {
                break;
            }
            if (viewport.isVisible(y, storageStatisticHeight)) {
                renderStorageStatistics(graphics, font, viewport.x(), lineHeight, networkStatistics, storage, y);
            }
            y += storageStatisticHeight;
        }
    }

    private static void renderStorageStatistics(final GuiGraphicsExtractor graphics, final Font font,
                                               final int x, final int lineHeight,
                                               final NetworkMonitorNetworkStatistics networkStatistics,
                                               final NetworkMonitorNetworkStatistics.StorageStatistics storage,
                                               final int y) {
        final float scale = getScale();
        final StorageType storageType = storage.type();
        SmallText.render(graphics, font, storageType.getName().getVisualOrderText(), x + 4 + 4, y, TEXT_DARK,
            false, scale);
        final double pct = networkStatistics.storageTypePct(storageType);
        final Component storedAndCapacity = createStoredWithCapacityTranslation(
            networkStatistics.stored(storageType),
            networkStatistics.capacity(storageType),
            pct,
            TEXT_DARK
        ).withColor(TEXT_DARK);
        SmallText.render(graphics, font, storedAndCapacity.getVisualOrderText(),
            x + 4 + 153 - (int) (font.width(storedAndCapacity) * scale),
            y, TEXT_DARK, false, scale);
        ProgressBarWidget.renderHorizontal(graphics, x + 4 + 4, y + lineHeight, 150, PROGRESS_BAR_HEIGHT, pct);
    }
}
