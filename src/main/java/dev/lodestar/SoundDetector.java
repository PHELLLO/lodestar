package dev.lodestar;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Marks places where machines are heard or seen moving, with rainbow tracers. */
public final class SoundDetector {
    private static final String[] MACHINE_SOUNDS = {"piston", "note_block", "comparator", "lever",
            "button", "pressure_plate", "door", "fence_gate", "dispenser", "furnace", "smoker",
            "brewing_stand", "beacon", "chest", "barrel", "shulker_box", "anvil.use", "tnt"};
    private static final long KEEP_MILLIS = 60_000;
    private static final double MERGE_DISTANCE = 8;

    private static final class Spot {
        Vec3 pos;
        long lastHeard;
    }

    private static final List<Spot> spots = new ArrayList<>();
    private static Level world;

    public static void onSound(String path, double x, double y, double z) {
        for (String name : MACHINE_SOUNDS) {
            if (path.contains(name)) {
                add(new Vec3(x, y, z), path);
                return;
            }
        }
    }

    /** Recent activity spots inside one chunk. */
    public static int countIn(int chunkX, int chunkZ) {
        int count = 0;
        for (Spot spot : spots) {
            if (((int) Math.floor(spot.pos.x) >> 4) == chunkX && ((int) Math.floor(spot.pos.z) >> 4) == chunkZ) count++;
        }
        return count;
    }

    /** Lit TNT is visible from much farther away than it can be heard. */
    public static void tick(Minecraft mc) {
        if (!Config.get().sound || mc.level == null) return;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof PrimedTnt) add(entity.position(), "TNT");
        }
    }

    public static void add(Vec3 pos, String what) {
        Minecraft mc = Minecraft.getInstance();
        if (!Config.get().sound || mc.player == null || mc.level == null) return;
        refresh(mc);
        long now = System.currentTimeMillis();
        for (Spot spot : spots) {
            if (spot.pos.distanceTo(pos) <= MERGE_DISTANCE) {
                spot.pos = pos;
                spot.lastHeard = now;
                return;
            }
        }
        Spot spot = new Spot();
        spot.pos = pos;
        spot.lastHeard = now;
        spots.add(spot);
        mc.player.displayClientMessage(Component.literal("[Lodestar] Activity (" + what + ") at "
                + (int) Math.floor(pos.x) + ", " + (int) Math.floor(pos.y) + ", " + (int) Math.floor(pos.z)), false);
    }

    private static void refresh(Minecraft mc) {
        if (mc.level != world) {
            world = mc.level;
            spots.clear();
        }
        long now = System.currentTimeMillis();
        spots.removeIf(s -> now - s.lastHeard > KEEP_MILLIS);
    }

    public static void render() {
        Minecraft mc = Minecraft.getInstance();
        if (!Config.get().sound || mc.player == null) return;
        refresh(mc);
        var camera = mc.gameRenderer.getMainCamera();
        Vec3 from = camera.position().add(new Vec3(camera.forwardVector()));
        float hue = (System.currentTimeMillis() % 3000) / 3000f;
        int i = 0;
        for (Spot spot : spots) {
            int color = 0xFF000000 | java.awt.Color.HSBtoRGB(hue + i++ * 0.13f, 1f, 1f);
            Gizmos.line(from, spot.pos, color, 3.0f).setAlwaysOnTop();
            Gizmos.cuboid(AABB.ofSize(spot.pos, 1, 1, 1), GizmoStyle.stroke(color, 3.0f)).setAlwaysOnTop();
        }
    }
}
