package com.lostboydev.toomanytask;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TodoManager extends SavedData {
    private final List<TodoItem> todos = new ArrayList<>();
    private static final String DATA_NAME = "toomanytasks_todos";

    public TodoManager() {
        // Add some example todos for new worlds
        addTodo("Welcome to TooManyTasks!");
        addTodo("Press R to open the todo list");
        addTodo("Click to mark items as complete");
    }

    public List<TodoItem> getTodos() {
        return new ArrayList<>(todos);
    }

    public void addTodo(String text) {
        todos.add(new TodoItem(text));
        setDirty();
    }

    public void removeTodo(UUID id) {
        todos.removeIf(todo -> todo.getId().equals(id));
        setDirty();
    }

    public void toggleTodo(UUID id) {
        for (TodoItem todo : todos) {
            if (todo.getId().equals(id)) {
                todo.setCompleted(!todo.isCompleted());
                setDirty();
                break;
            }
        }
    }

    public void updateTodo(UUID id, String newText) {
        for (TodoItem todo : todos) {
            if (todo.getId().equals(id)) {
                todo.setText(newText);
                setDirty();
                break;
            }
        }
    }

    public void clearCompleted() {
        todos.removeIf(TodoItem::isCompleted);
        setDirty();
    }

    public int getCompletedCount() {
        return (int) todos.stream().filter(TodoItem::isCompleted).count();
    }

    public int getTotalCount() {
        return todos.size();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag todoList = new ListTag();
        for (TodoItem todo : todos) {
            todoList.add(todo.toNBT());
        }
        tag.put("todos", todoList);
        return tag;
    }

    public static TodoManager load(CompoundTag tag, HolderLookup.Provider registries) {
        TodoManager manager = new TodoManager();
        manager.todos.clear(); // Remove default todos when loading from save
        
        ListTag todoList = tag.getList("todos", 10); // 10 is the NBT type for CompoundTag
        for (int i = 0; i < todoList.size(); i++) {
            CompoundTag todoTag = todoList.getCompound(i);
            manager.todos.add(TodoItem.fromNBT(todoTag));
        }
        return manager;
    }

    public static TodoManager get(ServerLevel level) {
        DimensionDataStorage storage = level.getDataStorage();
        return storage.computeIfAbsent(new SavedData.Factory<>(
            TodoManager::new,
            TodoManager::load,
            null
        ), DATA_NAME);
    }
} 