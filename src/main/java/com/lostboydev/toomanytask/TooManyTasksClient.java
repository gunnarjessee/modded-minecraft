
package com.lostboydev.toomanytask;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.lwjgl.glfw.GLFW;

@Mod(value = TooManyTasks.MODID, dist = Dist.CLIENT)

@EventBusSubscriber(modid = TooManyTasks.MODID, value = Dist.CLIENT)
public class TooManyTasksClient {

    public static KeyMapping OPEN_TODO_KEY;

    public TooManyTasksClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        container.getEventBus().addListener(TooManyTasksClient::onRegisterKeyMappings);
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        TooManyTasks.LOGGER.info(
            "HELLO FROM CLIENT SETUP");
        TooManyTasks.LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
    }
    
    static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        OPEN_TODO_KEY = new KeyMapping(
            "key.toomanytasks.open_todo",
            GLFW.GLFW_KEY_R,
            "key.categories.toomanytasks"
        );
        event.register(OPEN_TODO_KEY);
    }

}

@EventBusSubscriber(modid = TooManyTasks.MODID, value = Dist.CLIENT)
class ClientEventHandler {
    @SubscribeEvent
    static void onKeyInput(InputEvent.Key event) {
        if (TooManyTasksClient.OPEN_TODO_KEY != null && TooManyTasksClient.OPEN_TODO_KEY.consumeClick()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.screen == null) {
                minecraft.setScreen(new TodoScreen());
            }
        }
    }
}
