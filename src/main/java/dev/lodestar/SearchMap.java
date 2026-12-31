package dev.lodestar;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.ChunkPos;

/** North-up map of searched chunks, top right. One square is one chunk. */
public final class SearchMap {
    private static final int RADIUS = 30; // chunks shown in each direction
    private static final int CELL = 2;

    public static void render(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (!Config.get().map || mc.player == null || mc.level == null || mc.options.hideGui) return;
        String dimension = mc.level.dimension().identifier().toString();
        var searched = BaseScorer.searched(dimension);
        ChunkPos center = mc.player.chunkPosition();

        int size = (RADIUS * 2 + 1) * CELL;
        int left = graphics.guiWidth() - size - 4;
        int top = 4;
        graphics.fill(left, top, left + size, top + size, 0xA0000000);
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                if (!searched.contains(ChunkPos.asLong(center.x + dx, center.z + dz))) continue;
                int x = left + (dx + RADIUS) * CELL;
                int y = top + (dz + RADIUS) * CELL;
                graphics.fill(x, y, x + CELL, y + CELL, 0xC0447744);
            }
        }
        for (var base : BaseScorer.bases()) {
            int dx = (base.x() >> 4) - center.x;
            int dz = (base.z() >> 4) - center.z;
            if (!base.dimension().equals(dimension) || Math.abs(dx) > RADIUS || Math.abs(dz) > RADIUS) continue;
            int x = left + (dx + RADIUS) * CELL;
            int y = top + (dz + RADIUS) * CELL;
            graphics.fill(x - 1, y - 1, x + CELL + 1, y + CELL + 1, 0xFFFF3333);
        }
        int mid = RADIUS * CELL;
        graphics.fill(left + mid - 1, top + mid - 1, left + mid + CELL + 1, top + mid + CELL + 1, 0xFFFFFFFF);
        graphics.drawString(mc.font, "N", left + size / 2 - 2, top + 1, 0xFFFFFFFF);
    }
}
