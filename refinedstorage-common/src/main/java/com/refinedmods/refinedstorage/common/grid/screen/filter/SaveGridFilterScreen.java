package com.refinedmods.refinedstorage.common.grid.screen.filter;

import com.refinedmods.refinedstorage.common.grid.AbstractGridContainerMenu;
import com.refinedmods.refinedstorage.common.grid.screen.GridSearchFieldWidget;
import com.refinedmods.refinedstorage.common.support.AbstractBaseScreen;
import com.refinedmods.refinedstorage.common.support.amount.ActionButton;
import com.refinedmods.refinedstorage.common.support.amount.ActionIcon;
import com.refinedmods.refinedstorage.common.support.widget.History;

import java.util.ArrayList;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import static com.refinedmods.refinedstorage.common.support.Colors.textDark;
import static com.refinedmods.refinedstorage.common.support.Colors.textLight;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;
import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;

public class SaveGridFilterScreen extends AbstractBaseScreen<AbstractGridContainerMenu> {
    private static final Identifier TEXTURE = createIdentifier("textures/gui/save_grid_filter.png");
    private static final MutableComponent TITLE = createTranslation("gui", "grid.save_filter");
    private static final MutableComponent NAME = createTranslation("gui", "grid.save_filter.name");
    private static final MutableComponent QUERY = createTranslation("gui", "grid.save_filter.query");
    private static final MutableComponent SAVE = createTranslation("gui", "grid.save_filter.save");
    private static final Component CANCEL = Component.translatable("gui.cancel");
    private static final int NAME_MAX_LENGTH = 32;
    private static final int PLAYER_INVENTORY_Y = 106;

    private final Screen parent;
    private final Runnable onSave;
    private String name = "";
    private String query;

    @Nullable
    private EditBox nameField;
    @Nullable
    private GridSearchFieldWidget queryField;
    @Nullable
    private ActionButton saveButton;

    public SaveGridFilterScreen(final Screen parent,
                                final AbstractGridContainerMenu menu,
                                final Inventory playerInventory,
                                final String query,
                                final Runnable onSave) {
        super(menu, playerInventory, TITLE, 176, 188);
        menu.editFilter(PLAYER_INVENTORY_Y);
        this.parent = parent;
        this.onSave = onSave;
        this.query = query;
        this.inventoryLabelY = 94;
    }

    @Override
    protected void init() {
        super.init();
        nameField = new EditBox(font, leftPos + 9, topPos + 32, 134, font.lineHeight, NAME);
        nameField.setBordered(false);
        nameField.setTextColor(textLight);
        nameField.setMaxLength(NAME_MAX_LENGTH);
        nameField.setValue(name);
        nameField.setResponder(value -> {
            name = value;
            updateSaveButton();
        });
        addRenderableWidget(nameField);

        queryField = new GridSearchFieldWidget(font, leftPos + 9, topPos + 58, 158, new History(new ArrayList<>()));
        queryField.setAutoSelected(false);
        queryField.setValue(query);
        queryField.addListener(value -> {
            query = value;
            updateSaveButton();
        });
        addRenderableWidget(queryField);

        final ActionButton cancelButton = new ActionButton(leftPos + 7, topPos + 71, 60, 20, CANCEL, _ -> onClose());
        cancelButton.setIcon(ActionIcon.CANCEL);
        addRenderableWidget(cancelButton);

        saveButton = new ActionButton(leftPos + 109, topPos + 71, 60, 20, SAVE, _ -> trySave());
        addRenderableWidget(saveButton);

        setInitialFocus(nameField);
        updateSaveButton();
    }

    private boolean isValid() {
        return !name.isBlank() && !query.isBlank() && AbstractGridContainerMenu.isValidQuery(query);
    }

    private void updateSaveButton() {
        final boolean validQuery = AbstractGridContainerMenu.isValidQuery(query);
        if (queryField != null) {
            queryField.setValid(validQuery);
        }
        if (saveButton == null) {
            return;
        }
        saveButton.active = isValid();
        saveButton.setIcon(validQuery ? ActionIcon.SET : ActionIcon.ERROR);
    }

    private void trySave() {
        if (!isValid()) {
            return;
        }
        getMenu().addFilter(name.trim(), query.trim());
        onClose();
        onSave.run();
    }

    @Override
    public void onClose() {
        getMenu().stopEditingFilter();
        minecraft.setScreen(parent);
    }

    @Override
    protected void extractLabels(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
        graphics.text(font, title, titleLabelX, titleLabelY, textDark, false);
        graphics.text(font, NAME, 8, 20, textDark, false);
        graphics.text(font, QUERY, 8, 46, textDark, false);
        renderPlayerInventoryTitle(graphics);
    }

    @Override
    public boolean charTyped(final CharacterEvent event) {
        final EditBox focusedField = getFocusedField();
        return (focusedField != null && focusedField.charTyped(event)) || super.charTyped(event);
    }

    @Override
    public boolean keyPressed(final KeyEvent event) {
        final int key = event.key();
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            trySave();
            return true;
        }
        final EditBox focusedField = getFocusedField();
        if (focusedField != null && (focusedField.keyPressed(event) || focusedField.canConsumeInput())) {
            return true;
        }
        return super.keyPressed(event);
    }

    @Nullable
    private EditBox getFocusedField() {
        if (nameField != null && nameField.isFocused()) {
            return nameField;
        }
        if (queryField != null && queryField.isFocused()) {
            return queryField;
        }
        return null;
    }

    @Override
    protected Identifier getTexture() {
        return TEXTURE;
    }
}
