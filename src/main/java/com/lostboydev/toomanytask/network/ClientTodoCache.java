package com.lostboydev.toomanytask.network;

import com.lostboydev.toomanytask.TodoItem;
import com.lostboydev.toomanytask.TodoScreen;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public class ClientTodoCache {
    private static List<TodoItem> todos = new ArrayList<>();
    
    public static List<TodoItem> getTodos() {
        return new ArrayList<>(todos);
    }
    
    public static void updateTodos(List<TodoItem> newTodos) {
        todos.clear();
        todos.addAll(newTodos);
        
        // Update any open TodoScreen
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof TodoScreen todoScreen) {
            todoScreen.refreshTodos();
        }
    }
    
    public static void clear() {
        todos.clear();
    }
}