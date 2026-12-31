package dev.lodestar;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Highlights villagers and zombie villagers. */
public final class VillagerDetector {
    private static final int COLOR = 0xFF33FFFF;
    private static final Set<Long> reportedAreas = new HashSet<>();
    private static Level world;

    private static boolean isVillager(Entity entity) {
        return entity instanceof Villager || entity instanceof ZombieVillager;
    }

    /** One chat alert per 64x64 area, so a crowded village does not flood chat. */
    public static void tick(Minecraft mc) {
        if (mc.level != world) {
            world = mc.level;
            reportedAreas.clear();
        }
        if (!Config.get().villagers || mc.level == null || mc.player == null) return;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!isVillager(entity)) continue;
            long area = ((long) (entity.getBlockX() >> 6) << 32) | ((entity.getBlockZ() >> 6) & 0xFFFFFFFFL);
            if (reportedAreas.add(area)) {
                mc.player.displayClientMessage(Component.literal("[Lodestar] Villager at " + entity.getBlockX()
                        + ", " + entity.getBlockY() + ", " + entity.getBlockZ()), false);
            }
        }
    }

    public static void render() {
        Minecraft mc = Minecraft.getInstance();
        Config config = Config.get();
        if (!config.villagers || mc.level == null || mc.player == null) return;
        var camera = mc.gameRenderer.getMainCamera();
        Vec3 from = camera.position().add(new Vec3(camera.forwardVector()));
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!isVillager(entity)) continue;
            Gizmos.cuboid(entity.getBoundingBox(), GizmoStyle.stroke(COLOR, 2.5f)).setAlwaysOnTop();
            if (config.tracers) {
                Gizmos.line(from, entity.getBoundingBox().getCenter(), COLOR).setAlwaysOnTop();
            }
        }
    }
}
