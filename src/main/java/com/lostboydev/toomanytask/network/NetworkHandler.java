package com.lostboydev.toomanytask.network;

import com.lostboydev.toomanytask.TodoManager;
import com.lostboydev.toomanytask.TooManyTasks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class NetworkHandler {

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar("1");
        
        registrar.playToServer(
            TodoActionPacket.TYPE,
            TodoActionPacket.STREAM_CODEC,
            NetworkHandler::handleTodoAction
        );
        
        registrar.playToClient(
            TodoSyncPacket.TYPE,
            TodoSyncPacket.STREAM_CODEC,
            NetworkHandler::handleTodoSync
        );
    }

    public static void handleTodoAction(TodoActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().isServerbound() && context.player() instanceof ServerPlayer serverPlayer) {
                ServerLevel level = (ServerLevel) serverPlayer.level();
                TodoManager manager = TodoManager.get(level);
                
                switch (packet.action()) {
                    case ADD -> {
                        if (packet.text() != null) {
                            manager.addTodo(packet.text());
                        }
                    }
                    case REMOVE -> {
                        if (packet.todoId() != null) {
                            manager.removeTodo(packet.todoId());
                        }
                    }
                    case TOGGLE -> {
                        if (packet.todoId() != null) {
                            manager.toggleTodo(packet.todoId());
                        }
                    }
                    case UPDATE -> {
                        if (packet.todoId() != null && packet.text() != null) {
                            manager.updateTodo(packet.todoId(), packet.text());
                        }
                    }
                    case CLEAR_COMPLETED -> manager.clearCompleted();
                    case REQUEST_SYNC -> {
                        // Send current todos back to client
                        TodoSyncPacket syncPacket = new TodoSyncPacket(manager.getTodos());
                        context.reply(syncPacket);
                        return; // Don't send sync packet below
                    }
                }
                
                // Send updated todos to client
                TodoSyncPacket syncPacket = new TodoSyncPacket(manager.getTodos());
                context.reply(syncPacket);
            }
        });
    }

    public static void handleTodoSync(TodoSyncPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().isClientbound()) {
                // Update client-side todo cache
                ClientTodoCache.updateTodos(packet.todos());
            }
        });
    }
}