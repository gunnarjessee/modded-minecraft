package com.lostboydev.toomanytask;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.*;

/**
 * Client-side todo manager that works on both singleplayer and multiplayer.
 * Stores todos per server/world combination locally.
 */
public class ClientTodoManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(ClientTodoManager.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    
    private static ClientTodoManager instance;
    private Map<String, List<TodoItem>> todosByServer = new HashMap<>();
    private String currentServerId = null;
    
    private ClientTodoManager() {
        loadTodos();
    }
    
    public static ClientTodoManager getInstance() {
        if (instance == null) {
            instance = new ClientTodoManager();
        }
        return instance;
    }
    
    /**
     * Gets a unique identifier for the current server/world
     */
    private String getCurrentServerId() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return null;
        }
        
        if (mc.hasSingleplayerServer()) {
            // Singleplayer: use world name
            return "singleplayer_" + mc.getSingleplayerServer().getWorldData().getLevelName();
        } else {
            // Multiplayer: use server IP/name
            ServerData serverData = mc.getCurrentServer();
            if (serverData != null) {
                return "multiplayer_" + serverData.ip;
            } else {
                // Fallback: use level name if server data unavailable
                ClientLevel level = mc.level;
                return "unknown_" + level.dimension().location().toString();
            }
        }
    }
    
    /**
     * Updates the current server context
     */
    public void updateServerContext() {
        String newServerId = getCurrentServerId();
        if (!Objects.equals(currentServerId, newServerId)) {
            currentServerId = newServerId;
            if (currentServerId != null && !todosByServer.containsKey(currentServerId)) {
                // Initialize with welcome todos for new servers
                List<TodoItem> welcomeTodos = new ArrayList<>();
                welcomeTodos.add(new TodoItem("Welcome to TooManyTasks!"));
                welcomeTodos.add(new TodoItem("Press R to open the todo list"));
                welcomeTodos.add(new TodoItem("This list is saved per server/world"));
                todosByServer.put(currentServerId, welcomeTodos);
                saveTodos();
            }
        }
    }
    
    /**
     * Gets todos for current server/world
     */
    public List<TodoItem> getTodos() {
        updateServerContext();
        if (currentServerId == null) {
            return new ArrayList<>();
        }
        return todosByServer.getOrDefault(currentServerId, new ArrayList<>());
    }
    
    public void addTodo(String text) {
        updateServerContext();
        if (currentServerId == null) return;
        
        List<TodoItem> todos = todosByServer.computeIfAbsent(currentServerId, k -> new ArrayList<>());
        todos.add(new TodoItem(text));
        saveTodos();
    }
    
    public void removeTodo(UUID id) {
        updateServerContext();
        if (currentServerId == null) return;
        
        List<TodoItem> todos = todosByServer.get(currentServerId);
        if (todos != null) {
            todos.removeIf(todo -> todo.getId().equals(id));
            saveTodos();
        }
    }
    
    public void toggleTodo(UUID id) {
        updateServerContext();
        if (currentServerId == null) return;
        
        List<TodoItem> todos = todosByServer.get(currentServerId);
        if (todos != null) {
            for (TodoItem todo : todos) {
                if (todo.getId().equals(id)) {
                    todo.setCompleted(!todo.isCompleted());
                    saveTodos();
                    break;
                }
            }
        }
    }
    
    public void updateTodo(UUID id, String newText) {
        updateServerContext();
        if (currentServerId == null) return;
        
        List<TodoItem> todos = todosByServer.get(currentServerId);
        if (todos != null) {
            for (TodoItem todo : todos) {
                if (todo.getId().equals(id)) {
                    todo.setText(newText);
                    saveTodos();
                    break;
                }
            }
        }
    }
    
    public void clearCompleted() {
        updateServerContext();
        if (currentServerId == null) return;
        
        List<TodoItem> todos = todosByServer.get(currentServerId);
        if (todos != null) {
            todos.removeIf(TodoItem::isCompleted);
            saveTodos();
        }
    }
    
    public int getCompletedCount() {
        return (int) getTodos().stream().filter(TodoItem::isCompleted).count();
    }
    
    public int getTotalCount() {
        return getTodos().size();
    }
    
    /**
     * Gets the data file for storing todos
     */
    private File getTodosFile() {
        File configDir = new File(Minecraft.getInstance().gameDirectory, "config");
        if (!configDir.exists()) {
            configDir.mkdirs();
        }
        return new File(configDir, "toomanytasks_todos.json");
    }
    
    /**
     * Saves todos to JSON file
     */
    private void saveTodos() {
        try (FileWriter writer = new FileWriter(getTodosFile())) {
            GSON.toJson(todosByServer, writer);
            LOGGER.debug("Saved todos for {} servers", todosByServer.size());
        } catch (IOException e) {
            LOGGER.error("Failed to save todos", e);
        }
    }
    
    /**
     * Loads todos from JSON file
     */
    private void loadTodos() {
        File todosFile = getTodosFile();
        if (!todosFile.exists()) {
            LOGGER.debug("No existing todos file found");
            return;
        }
        
        try (FileReader reader = new FileReader(todosFile)) {
            Type type = new TypeToken<Map<String, List<TodoItem>>>(){}.getType();
            Map<String, List<TodoItem>> loaded = GSON.fromJson(reader, type);
            if (loaded != null) {
                todosByServer = loaded;
                LOGGER.debug("Loaded todos for {} servers", todosByServer.size());
            }
        } catch (IOException e) {
            LOGGER.error("Failed to load todos", e);
        }
    }
    
    /**
     * Gets current server display name for UI
     */
    public String getCurrentServerName() {
        updateServerContext();
        if (currentServerId == null) {
            return "Unknown";
        }
        
        if (currentServerId.startsWith("singleplayer_")) {
            return currentServerId.substring("singleplayer_".length());
        } else if (currentServerId.startsWith("multiplayer_")) {
            return currentServerId.substring("multiplayer_".length());
        } else {
            return currentServerId;
        }
    }
}