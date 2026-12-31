package dev.lodestar;

import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SettingsScreen extends Screen {
    public SettingsScreen() {
        super(Component.literal("Lodestar"));
    }

    @Override
    protected void init() {
        Config c = Config.get();
        int left = width / 2 - 204;
        int right = width / 2 + 4;

        for (int i = 0; i < Config.TYPES.length; i++) {
            int n = i;
            int y = 22 + i * 19;
            option(left, y, 134, () -> Config.TYPES[n] + ": " + onOff(c.show[n]),
                    () -> c.show[n] = !c.show[n]);
            option(left + 138, y, 60, () -> Config.COLOR_NAMES[Math.floorMod(c.color[n], Config.COLORS.length)],
                    () -> c.color[n] = Math.floorMod(c.color[n] + 1, Config.COLORS.length));
        }

        option(left, 22 + Config.TYPES.length * 19, 198, () -> "Anchor detector: " + onOff(c.anchors),
                () -> c.anchors = !c.anchors);

        int extra = 22 + (Config.TYPES.length + 1) * 19;
        option(left, extra, 98, () -> "Player blk: " + onOff(c.playerBlocks), () -> c.playerBlocks = !c.playerBlocks);
        option(left + 100, extra, 98, () -> "Map: " + onOff(c.map), () -> c.map = !c.map);

        int y = 22;
        option(right, y, 200, () -> "Chest ESP: " + onOff(c.esp), () -> c.esp = !c.esp);
        option(right, y += 19, 200, () -> "Box style: " + (c.filled ? "Filled" : "Outline"), () -> c.filled = !c.filled);
        option(right, y += 19, 200, () -> "Tracers: " + onOff(c.tracers), () -> c.tracers = !c.tracers);
        option(right, y += 19, 200, () -> "Range: " + c.range + " chunks",
                () -> c.range = c.range >= 32 ? 4 : c.range + 4);
        option(right, y += 19, 200, () -> "Freecam speed: " + c.flySpeed, () -> c.flySpeed = c.flySpeed % 5 + 1);
        option(right, y += 19, 98, () -> "Finder: " + onOff(c.finder), () -> c.finder = !c.finder);
        option(right + 102, y, 98, () -> "Min score: " + c.minScore,
                () -> c.minScore = c.minScore >= 100 ? 10 : c.minScore + 10);
        option(right, y += 19, 98, () -> "Shulkers: " + onOff(c.shulkerAlerts), () -> c.shulkerAlerts = !c.shulkerAlerts);
        option(right + 102, y, 98, () -> "Log: " + onOff(c.logging), () -> c.logging = !c.logging);
        option(right, y += 19, 98, () -> "Base list: " + onOff(c.baseList), () -> c.baseList = !c.baseList);
        addRenderableWidget(Button.builder(Component.literal("Clear list"), b -> BaseScorer.clearBases())
                .bounds(right + 102, y, 98, 18).build());
        option(right, y += 19, 98, () -> "Sounds: " + onOff(c.sound), () -> c.sound = !c.sound);
        option(right, y + 19, 98, () -> "Spawners: " + onOff(c.spawner), () -> c.spawner = !c.spawner);
        option(right + 102, y + 19, 98, () -> "Villagers: " + onOff(c.villagers), () -> c.villagers = !c.villagers);
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(right + 102, y, 98, 18).build());
    }

    private void option(int x, int y, int w, Supplier<String> label, Runnable change) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), button -> {
            change.run();
            button.setMessage(Component.literal(label.get()));
        }).bounds(x, y, w, 18).build());
    }

    private static String onOff(boolean on) {
        return on ? "ON" : "OFF";
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 8, 0xFFFFFFFF);
    }

    @Override
    public void removed() {
        Config.get().save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
