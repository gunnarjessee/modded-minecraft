package com.lostboydev.toomanytask;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TodoScreen extends Screen {
    private static final int GUI_WIDTH = 256;
    private static final int GUI_HEIGHT = 200;
    private static final int ITEM_HEIGHT = 20;
    private static final int SCROLLBAR_WIDTH = 6;
    
    private int guiLeft;
    private int guiTop;
    private EditBox addTodoBox;
    private Button addButton;
    private Button clearCompletedButton;
    private List<TodoItem> todos = new ArrayList<>();
    private int scrollOffset = 0;
    private UUID editingTodoId = null;
    private EditBox editingBox;
    private int maxVisibleItems;
    
    public TodoScreen() {
        super(Component.translatable("gui.toomanytasks.todo_title"));
    }

    @Override
    protected void init() {
        super.init();
        
        this.guiLeft = (this.width - GUI_WIDTH) / 2;
        this.guiTop = (this.height - GUI_HEIGHT) / 2;
        // Calculate visible area: GUI_HEIGHT - title area (55) - bottom area (35) = 110 pixels
        // 110 / 20 (ITEM_HEIGHT) = 5.5, so 5 items visible
        this.maxVisibleItems = (GUI_HEIGHT - 90) / ITEM_HEIGHT;
        
        // Add todo input box (moved down to give title more space)
        this.addTodoBox = new EditBox(this.font, guiLeft + 10, guiTop + 25, GUI_WIDTH - 80, 20, Component.empty());
        this.addTodoBox.setMaxLength(100);
        this.addTodoBox.setValue("");
        
        // Add button
        this.addButton = Button.builder(Component.translatable("gui.toomanytasks.add"), button -> {
            String text = addTodoBox.getValue().trim();
            if (!text.isEmpty()) {
                addTodo(text);
                addTodoBox.setValue("");
            }
        }).bounds(guiLeft + GUI_WIDTH - 65, guiTop + 25, 55, 20).build();
        
        // Clear completed button
        this.clearCompletedButton = Button.builder(Component.translatable("gui.toomanytasks.clear_completed"), button -> {
            clearCompleted();
        }).bounds(guiLeft + 10, guiTop + GUI_HEIGHT - 30, 100, 20).build();
        
        // Add components to screen
        this.addRenderableWidget(addTodoBox);
        this.addRenderableWidget(addButton);
        this.addRenderableWidget(clearCompletedButton);
        
        // Load todos from server
        loadTodos();
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Override to prevent any default background blur effects
        // Do nothing - we'll handle our own background
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        // Render background (simple colored rectangle for now)
        guiGraphics.fill(guiLeft, guiTop, guiLeft + GUI_WIDTH, guiTop + GUI_HEIGHT, 0x88000000);
        guiGraphics.fill(guiLeft + 1, guiTop + 1, guiLeft + GUI_WIDTH - 1, guiTop + GUI_HEIGHT - 1, 0xFF222222);
        
        // Render title (fixed position with more margin)
        guiGraphics.drawCenteredString(this.font, this.title, guiLeft + GUI_WIDTH / 2, guiTop + 5, 0xFFFFFF);
        
        // Render todo items
        renderTodoItems(guiGraphics, mouseX, mouseY);
        
        // Render scrollbar if needed (inside the GUI bounds)
        if (todos.size() > maxVisibleItems) {
            renderScrollbar(guiGraphics);
        }
        
        // Render stats
        String stats = String.format("%d/%d completed", getCompletedCount(), todos.size());
        guiGraphics.drawString(this.font, stats, guiLeft + GUI_WIDTH - 80, guiTop + GUI_HEIGHT - 20, 0x888888);
        
        // Render widgets (input box, buttons) - this should not blur other elements
        super.render(guiGraphics, mouseX, mouseY, partialTicks);
    }

    private void renderTodoItems(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int startY = guiTop + 55; // Moved down to account for input box
        int endIndex = Math.min(scrollOffset + maxVisibleItems, todos.size());
        
        for (int i = scrollOffset; i < endIndex; i++) {
            TodoItem todo = todos.get(i);
            int y = startY + (i - scrollOffset) * ITEM_HEIGHT;
            
            if (editingTodoId != null && editingTodoId.equals(todo.getId())) {
                // Render editing box
                if (editingBox == null) {
                    editingBox = new EditBox(this.font, guiLeft + 30, y, GUI_WIDTH - 70, 16, Component.empty());
                    editingBox.setValue(todo.getText());
                    editingBox.setMaxLength(100);
                    editingBox.setFocused(true);
                }
                editingBox.render(guiGraphics, mouseX, mouseY, 0);
            } else {
                // Render todo item
                String displayText = todo.getText();
                // Calculate available width: total width - margins - delete button - scrollbar space
                int availableWidth = GUI_WIDTH - 20 - 15 - 20; // 20 left margin + 15 delete button + 20 scrollbar space
                String prefix = todo.isCompleted() ? "☑ " : "☐ ";
                while (this.font.width(prefix + displayText) > availableWidth && displayText.length() > 3) {
                    displayText = displayText.substring(0, displayText.length() - 1);
                }
                if (!displayText.equals(todo.getText()) && displayText.length() > 3) {
                    displayText = displayText.substring(0, displayText.length() - 3) + "...";
                }
                
                int textColor = todo.isCompleted() ? 0x888888 : 0xFFFFFF;
                
                guiGraphics.drawString(this.font, prefix + displayText, guiLeft + 10, y + 2, textColor);
                
                // Render delete button (no hover effect) - moved left to avoid scrollbar overlap
                guiGraphics.drawString(this.font, "×", guiLeft + GUI_WIDTH - 25, y + 2, 0xFF0000);
            }
        }
    }

    private void renderScrollbar(GuiGraphics guiGraphics) {
        int scrollbarX = guiLeft + GUI_WIDTH - SCROLLBAR_WIDTH - 8;
        int scrollbarY = guiTop + 55; // Moved down to match todo items
        int scrollbarHeight = maxVisibleItems * ITEM_HEIGHT;
        
        // Ensure scrollbar doesn't extend beyond GUI bounds
        int maxScrollbarY = guiTop + GUI_HEIGHT - 30;
        if (scrollbarY + scrollbarHeight > maxScrollbarY) {
            scrollbarHeight = maxScrollbarY - scrollbarY;
        }
        
        // Background
        guiGraphics.fill(scrollbarX, scrollbarY, scrollbarX + SCROLLBAR_WIDTH, scrollbarY + scrollbarHeight, 0x88000000);
        
        // Thumb
        int maxScroll = Math.max(1, todos.size() - maxVisibleItems);
        int thumbHeight = Math.max(10, (maxVisibleItems * scrollbarHeight) / todos.size());
        int thumbY = scrollbarY + (scrollOffset * (scrollbarHeight - thumbHeight)) / maxScroll;
        guiGraphics.fill(scrollbarX, thumbY, scrollbarX + SCROLLBAR_WIDTH, thumbY + thumbHeight, 0x88FFFFFF);
        
        // Border
        guiGraphics.fill(scrollbarX, scrollbarY, scrollbarX + 1, scrollbarY + scrollbarHeight, 0x88FFFFFF);
        guiGraphics.fill(scrollbarX + SCROLLBAR_WIDTH - 1, scrollbarY, scrollbarX + SCROLLBAR_WIDTH, scrollbarY + scrollbarHeight, 0x88FFFFFF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        
        // Handle scrollbar clicks
        if (button == 0 && todos.size() > maxVisibleItems) {
            int scrollbarX = guiLeft + GUI_WIDTH - SCROLLBAR_WIDTH - 8;
            int scrollbarY = guiTop + 55; // Moved down to match todo items
            int scrollbarHeight = maxVisibleItems * ITEM_HEIGHT;
            
            // Ensure scrollbar doesn't extend beyond GUI bounds
            int maxScrollbarY = guiTop + GUI_HEIGHT - 30;
            if (scrollbarY + scrollbarHeight > maxScrollbarY) {
                scrollbarHeight = maxScrollbarY - scrollbarY;
            }
            
            if (mouseX >= scrollbarX && mouseX <= scrollbarX + SCROLLBAR_WIDTH &&
                mouseY >= scrollbarY && mouseY <= scrollbarY + scrollbarHeight) {
                
                // Calculate scroll position based on click
                double clickRatio = (mouseY - scrollbarY) / (double) scrollbarHeight;
                int maxScroll = todos.size() - maxVisibleItems;
                scrollOffset = (int) (clickRatio * maxScroll);
                scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset));
                return true;
            }
        }
        
        // Handle todo item clicks
        if (button == 0) { // Left click
            int startY = guiTop + 55; // Moved down to match todo items
            int endIndex = Math.min(scrollOffset + maxVisibleItems, todos.size());
            
            for (int i = scrollOffset; i < endIndex; i++) {
                TodoItem todo = todos.get(i);
                int y = startY + (i - scrollOffset) * ITEM_HEIGHT;
                
                if (mouseY >= y && mouseY <= y + ITEM_HEIGHT) {
                    if (mouseX >= guiLeft + 10 && mouseX <= guiLeft + GUI_WIDTH - 35) {
                        // Toggle completion or start editing
                        if (editingTodoId == null) {
                            toggleTodo(todo.getId());
                        }
                    } else if (mouseX >= guiLeft + GUI_WIDTH - 30 && mouseX <= guiLeft + GUI_WIDTH - 15) {
                        // Delete button (adjusted click area to match new position)
                        removeTodo(todo.getId());
                    }
                    return true;
                }
            }
        }
        
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (editingBox != null && editingBox.isFocused()) {
            if (keyCode == 256) { // ESC
                editingTodoId = null;
                editingBox = null;
                return true;
            } else if (keyCode == 257) { // ENTER
                if (editingTodoId != null) {
                    updateTodo(editingTodoId, editingBox.getValue().trim());
                    editingTodoId = null;
                    editingBox = null;
                }
                return true;
            }
            return editingBox.keyPressed(keyCode, scanCode, modifiers);
        }
        
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        if (todos.size() > maxVisibleItems) {
            int maxScroll = todos.size() - maxVisibleItems;
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - (int) deltaY));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, deltaX, deltaY);
    }

    private void loadTodos() {
        // Load todos from client-side manager
        todos.clear();
        todos.addAll(ClientTodoManager.getInstance().getTodos());
    }

    private void addTodo(String text) {
        ClientTodoManager.getInstance().addTodo(text);
        refreshTodos();
    }

    private void removeTodo(UUID id) {
        ClientTodoManager.getInstance().removeTodo(id);
        refreshTodos();
    }

    private void toggleTodo(UUID id) {
        ClientTodoManager.getInstance().toggleTodo(id);
        refreshTodos();
    }

    private void updateTodo(UUID id, String newText) {
        ClientTodoManager.getInstance().updateTodo(id, newText);
        refreshTodos();
    }

    private void clearCompleted() {
        ClientTodoManager.getInstance().clearCompleted();
        refreshTodos();
    }

    private int getCompletedCount() {
        return ClientTodoManager.getInstance().getCompletedCount();
    }

    public void refreshTodos() {
        // Update the displayed todos from the client manager
        todos.clear();
        todos.addAll(ClientTodoManager.getInstance().getTodos());
        // Reset scroll if necessary
        int maxScroll = Math.max(0, todos.size() - maxVisibleItems);
        scrollOffset = Math.min(scrollOffset, maxScroll);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
} 