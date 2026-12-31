package dev.lodestar;

import java.util.Comparator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Nearest reported bases in the current dimension, top left. */
public final class BaseHud {
    private static final String[] COMPASS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

    public static void render(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (!Config.get().baseList || mc.player == null || mc.level == null || mc.options.hideGui) return;
        String dimension = mc.level.dimension().identifier().toString();
        var nearest = StorageScanner.bases().stream()
                .filter(b -> b.dimension().equals(dimension))
                .sorted(Comparator.comparingDouble(b -> Math.hypot(b.x() - mc.player.getX(), b.z() - mc.player.getZ())))
                .limit(5)
                .toList();
        if (nearest.isEmpty()) return;

        graphics.drawString(mc.font, "Possible bases", 4, 4, 0xFFFFFF33);
        int y = 15;
        for (var base : nearest) {
            double dx = base.x() - mc.player.getX();
            double dz = base.z() - mc.player.getZ();
            // Minecraft angles: 0 is south, 90 is west
            double angle = Math.toDegrees(Math.atan2(-dx, dz));
            String direction = COMPASS[Math.floorMod((int) Math.round(angle / 45.0), 8)];
            String line = base.x() + ", " + base.y() + ", " + base.z() + "  "
                    + (int) Math.hypot(dx, dz) + "m " + direction;
            graphics.drawString(mc.font, line, 4, y, 0xFFFFFFFF);
            y += 10;
        }
    }
}
