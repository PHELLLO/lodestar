package dev.lodestar;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class Lodestar implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("lodestar", "main"));
        KeyMapping esp = key("esp", GLFW.GLFW_KEY_R, category);
        KeyMapping freecam = key("freecam", GLFW.GLFW_KEY_V, category);
        KeyMapping finder = key("finder", GLFW.GLFW_KEY_N, category);
        KeyMapping tracers = key("tracers", GLFW.GLFW_KEY_Y, category);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (esp.consumeClick()) {
                StorageScanner.esp = !StorageScanner.esp;
                say(mc, "Chest ESP", StorageScanner.esp);
            }
            while (tracers.consumeClick()) {
                StorageScanner.tracers = !StorageScanner.tracers;
                say(mc, "Tracers", StorageScanner.tracers);
            }
            while (finder.consumeClick()) {
                StorageScanner.finder = !StorageScanner.finder;
                say(mc, "Base Finder", StorageScanner.finder);
            }
            while (freecam.consumeClick()) {
                Freecam.toggle(mc);
                say(mc, "Freecam", Freecam.active);
            }
            Freecam.tick(mc);
            StorageScanner.tick(mc);
        });

        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(context -> StorageScanner.render());
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category category) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.lodestar." + name, InputConstants.Type.KEYSYM, code, category));
    }

    private static void say(Minecraft mc, String name, boolean on) {
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal(name + (on ? " ON" : " OFF")), true);
        }
    }
}
