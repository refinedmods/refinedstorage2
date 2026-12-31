package com.refinedmods.refinedstorage.common.support;

import java.util.Map;
import java.util.function.IntConsumer;

public final class Colors {
    public static int textDark;
    public static int textLight;
    public static int textSecondary;
    public static int textError;
    public static int textHelp;
    public static int textPinHint;
    public static int textAutocraftableHint;
    public static int textTaskCompletedToastTitle;

    public static int sideButtonHoverOverlay;

    public static int searchSyntaxIdentifier;
    public static int searchSyntaxOperator;
    public static int searchSyntaxParenthesis;
    public static int searchSyntaxNumber;

    public static int gridInactiveBackground;
    public static int gridSlotUnavailable;
    public static int gridSlotAutocraftable;
    public static int gridSlotPatternInInventory;
    public static int gridSlotPin;
    public static int gridSlotDraggedPinOverlay;
    public static int gridFilterActive;
    public static int gridFilterQuery;
    public static int patternGridAlternativeRowBackground;

    public static int autocrafterManagerInactiveBackground;

    public static int autocraftingMonitorInactiveBackground;
    public static int autocraftingMonitorItem;
    public static int autocraftingMonitorItemHover;
    public static int autocraftingMonitorProcessing;
    public static int autocraftingMonitorProcessingHover;
    public static int autocraftingMonitorScheduled;
    public static int autocraftingMonitorScheduledHover;
    public static int autocraftingMonitorCrafting;
    public static int autocraftingMonitorCraftingHover;
    public static int autocraftingMonitorProgress;
    public static int autocraftingMonitorProgressBackground;

    public static int autocraftingPreviewItem;
    public static int autocraftingPreviewItemHover;
    public static int autocraftingPreviewToCraft;
    public static int autocraftingPreviewToCraftHover;
    public static int autocraftingPreviewMissing;
    public static int autocraftingPreviewMissingHover;

    public static int autocraftingPreviewTreeNode;
    public static int autocraftingPreviewTreeNodeHover;
    public static int autocraftingPreviewTreeNodeToCraft;
    public static int autocraftingPreviewTreeNodeToCraftHover;
    public static int autocraftingPreviewTreeNodeMissing;
    public static int autocraftingPreviewTreeNodeMissingHover;
    public static int autocraftingPreviewTreeNodeInactiveOverlay;
    public static int autocraftingPreviewTreeLine;
    public static int autocraftingPreviewTreeLineInactive;

    public static int networkMonitorInactiveBackground;
    public static int networkMonitorTreeLine;

    public static int diskLedInactive;
    public static int diskLedNormal;
    public static int diskLedNearCapacity;
    public static int diskLedFull;

    static final Map<String, IntConsumer> SETTERS = Map.ofEntries(
        Map.entry("text_dark", color -> textDark = color),
        Map.entry("text_light", color -> textLight = color),
        Map.entry("text_secondary", color -> textSecondary = color),
        Map.entry("text_error", color -> textError = color),
        Map.entry("text_help", color -> textHelp = color),
        Map.entry("text_pin_hint", color -> textPinHint = color),
        Map.entry("text_autocraftable_hint", color -> textAutocraftableHint = color),
        Map.entry("text_task_completed_toast_title", color -> textTaskCompletedToastTitle = color),
        Map.entry("side_button_hover_overlay", color -> sideButtonHoverOverlay = color),
        Map.entry("search_syntax_identifier", color -> searchSyntaxIdentifier = color),
        Map.entry("search_syntax_operator", color -> searchSyntaxOperator = color),
        Map.entry("search_syntax_parenthesis", color -> searchSyntaxParenthesis = color),
        Map.entry("search_syntax_number", color -> searchSyntaxNumber = color),
        Map.entry("grid_inactive_background", color -> gridInactiveBackground = color),
        Map.entry("grid_slot_unavailable", color -> gridSlotUnavailable = color),
        Map.entry("grid_slot_autocraftable", color -> gridSlotAutocraftable = color),
        Map.entry("grid_slot_pattern_in_inventory", color -> gridSlotPatternInInventory = color),
        Map.entry("grid_slot_pin", color -> gridSlotPin = color),
        Map.entry("grid_slot_dragged_pin_overlay", color -> gridSlotDraggedPinOverlay = color),
        Map.entry("grid_filter_active", color -> gridFilterActive = color),
        Map.entry("grid_filter_query", color -> gridFilterQuery = color),
        Map.entry("pattern_grid_alternative_row_background", color -> patternGridAlternativeRowBackground = color),
        Map.entry("autocrafter_manager_inactive_background", color -> autocrafterManagerInactiveBackground = color),
        Map.entry("autocrafting_monitor_inactive_background",
            color -> autocraftingMonitorInactiveBackground = color),
        Map.entry("autocrafting_monitor_item", color -> autocraftingMonitorItem = color),
        Map.entry("autocrafting_monitor_item_hover", color -> autocraftingMonitorItemHover = color),
        Map.entry("autocrafting_monitor_processing", color -> autocraftingMonitorProcessing = color),
        Map.entry("autocrafting_monitor_processing_hover", color -> autocraftingMonitorProcessingHover = color),
        Map.entry("autocrafting_monitor_scheduled", color -> autocraftingMonitorScheduled = color),
        Map.entry("autocrafting_monitor_scheduled_hover", color -> autocraftingMonitorScheduledHover = color),
        Map.entry("autocrafting_monitor_crafting", color -> autocraftingMonitorCrafting = color),
        Map.entry("autocrafting_monitor_crafting_hover", color -> autocraftingMonitorCraftingHover = color),
        Map.entry("autocrafting_monitor_progress", color -> autocraftingMonitorProgress = color),
        Map.entry("autocrafting_monitor_progress_background",
            color -> autocraftingMonitorProgressBackground = color),
        Map.entry("autocrafting_preview_item", color -> autocraftingPreviewItem = color),
        Map.entry("autocrafting_preview_item_hover", color -> autocraftingPreviewItemHover = color),
        Map.entry("autocrafting_preview_to_craft", color -> autocraftingPreviewToCraft = color),
        Map.entry("autocrafting_preview_to_craft_hover", color -> autocraftingPreviewToCraftHover = color),
        Map.entry("autocrafting_preview_missing", color -> autocraftingPreviewMissing = color),
        Map.entry("autocrafting_preview_missing_hover", color -> autocraftingPreviewMissingHover = color),
        Map.entry("autocrafting_preview_tree_node", color -> autocraftingPreviewTreeNode = color),
        Map.entry("autocrafting_preview_tree_node_hover", color -> autocraftingPreviewTreeNodeHover = color),
        Map.entry("autocrafting_preview_tree_node_to_craft", color -> autocraftingPreviewTreeNodeToCraft = color),
        Map.entry("autocrafting_preview_tree_node_to_craft_hover",
            color -> autocraftingPreviewTreeNodeToCraftHover = color),
        Map.entry("autocrafting_preview_tree_node_missing", color -> autocraftingPreviewTreeNodeMissing = color),
        Map.entry("autocrafting_preview_tree_node_missing_hover",
            color -> autocraftingPreviewTreeNodeMissingHover = color),
        Map.entry("autocrafting_preview_tree_node_inactive_overlay",
            color -> autocraftingPreviewTreeNodeInactiveOverlay = color),
        Map.entry("autocrafting_preview_tree_line", color -> autocraftingPreviewTreeLine = color),
        Map.entry("autocrafting_preview_tree_line_inactive", color -> autocraftingPreviewTreeLineInactive = color),
        Map.entry("network_monitor_inactive_background", color -> networkMonitorInactiveBackground = color),
        Map.entry("network_monitor_tree_line", color -> networkMonitorTreeLine = color),
        Map.entry("disk_led_inactive", color -> diskLedInactive = color),
        Map.entry("disk_led_normal", color -> diskLedNormal = color),
        Map.entry("disk_led_near_capacity", color -> diskLedNearCapacity = color),
        Map.entry("disk_led_full", color -> diskLedFull = color)
    );

    private Colors() {
    }
}
