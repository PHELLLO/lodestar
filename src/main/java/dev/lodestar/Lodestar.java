package dev.lodestar;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class Lodestar implements ClientModInitializer {
    static final List<KeyMapping> KEYS = new ArrayList<>();

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("lodestar", "main"));
        KeyMapping esp = key("esp", GLFW.GLFW_KEY_R, category);
        KeyMapping freecam = key("freecam", GLFW.GLFW_KEY_V, category);
        KeyMapping finder = key("finder", GLFW.GLFW_KEY_N, category);
        KeyMapping tracers = key("tracers", GLFW.GLFW_KEY_Y, category);

        KeyMapping sound = key("sound", GLFW.GLFW_KEY_M, category);
        KeyMapping villagers = key("villagers", GLFW.GLFW_KEY_B, category);
        KeyMapping anchors = key("anchors", GLFW.GLFW_KEY_K, category);
        KeyMapping map = key("map", GLFW.GLFW_KEY_J, category);
        KeyMapping menu = key("menu", GLFW.GLFW_KEY_RIGHT_SHIFT, category);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("lodestar", "bases"),
                (graphics, delta) -> {
                    BaseHud.render(graphics);
                    SearchMap.render(graphics);
                });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (esp.consumeClick()) {
                Config.get().esp = !Config.get().esp;
                Config.get().save();
                say(mc, "Chest ESP", Config.get().esp);
            }
            while (tracers.consumeClick()) {
                Config.get().tracers = !Config.get().tracers;
                Config.get().save();
                say(mc, "Tracers", Config.get().tracers);
            }
            while (finder.consumeClick()) {
                Config.get().finder = !Config.get().finder;
                Config.get().save();
                say(mc, "Base Finder", Config.get().finder);
            }
            while (freecam.consumeClick()) {
                Freecam.toggle(mc);
                say(mc, "Freecam", Freecam.active);
            }
            while (sound.consumeClick()) {
                Config.get().sound = !Config.get().sound;
                Config.get().save();
                say(mc, "Sound Detector", Config.get().sound);
            }
            while (villagers.consumeClick()) {
                Config.get().villagers = !Config.get().villagers;
                Config.get().save();
                say(mc, "Villager Detector", Config.get().villagers);
            }
            while (anchors.consumeClick()) {
                Config.get().anchors = !Config.get().anchors;
                Config.get().save();
                say(mc, "Anchor Detector", Config.get().anchors);
            }
            while (map.consumeClick()) {
                Config.get().map = !Config.get().map;
                Config.get().save();
                say(mc, "Search Map", Config.get().map);
            }
            while (menu.consumeClick()) {
                if (mc.screen == null) mc.setScreen(new SettingsScreen());
            }
            Freecam.tick(mc);
            StorageScanner.tick(mc);
            BaseScorer.tick(mc);
            SoundDetector.tick(mc);
            VillagerDetector.tick(mc);
            AnchorDetector.tick(mc);
        });

        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(context -> {
            StorageScanner.render();
            SoundDetector.render();
            VillagerDetector.render();
            AnchorDetector.render();
            BaseScorer.render();
        });
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category category) {
        KeyMapping mapping = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.lodestar." + name, InputConstants.Type.KEYSYM, code, category));
        KEYS.add(mapping);
        return mapping;
    }

    private static void say(Minecraft mc, String name, boolean on) {
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal(name + (on ? " ON" : " OFF")), true);
        }
    }
}
