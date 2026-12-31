package dev.lodestar;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class StorageScanner {
    private record Hit(BlockPos pos, int color) {}

    private static final List<Hit> hits = new ArrayList<>();
    private static final List<BlockPos> spawners = new ArrayList<>();
    private static final Set<Long> seenSpawners = new HashSet<>();
    private static Level world;
    private static int timer;

    public static void tick(Minecraft mc) {
        if (mc.level != world) {
            world = mc.level;
            hits.clear();
            spawners.clear();
            seenSpawners.clear();
        }
        if (mc.level == null || mc.player == null) return;
        Config config = Config.get();
        if (!config.esp && !config.spawner) {
            hits.clear();
            spawners.clear();
            return;
        }
        if (++timer < 10) return; // rescan twice a second
        timer = 0;
        hits.clear();
        spawners.clear();

        ChunkPos center = mc.player.chunkPosition();
        int radius = Math.min(config.range, mc.options.getEffectiveRenderDistance());
        for (int cx = center.x - radius; cx <= center.x + radius; cx++) {
            for (int cz = center.z - radius; cz <= center.z + radius; cz++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    int type = type(be);
                    if (type < 0) continue;
                    if (config.spawner && be instanceof SpawnerBlockEntity) {
                        BlockPos pos = be.getBlockPos();
                        spawners.add(pos);
                        if (seenSpawners.add(pos.asLong())) {
                            mc.player.displayClientMessage(Component.literal("[Lodestar] Spawner at "
                                    + pos.getX() + ", " + pos.getY() + ", " + pos.getZ()), false);
                        }
                    } else if (config.show[type]) {
                        int color = Config.COLORS[Math.floorMod(config.color[type], Config.COLORS.length)];
                        hits.add(new Hit(be.getBlockPos(), color));
                    }
                }
            }
        }
    }

    /** Index into Config.TYPES, or -1 for other block entities. */
    private static int type(BlockEntity be) {
        if (be instanceof TrappedChestBlockEntity) return 1;
        if (be instanceof ChestBlockEntity) return 0;
        if (be instanceof EnderChestBlockEntity) return 2;
        if (be instanceof ShulkerBoxBlockEntity) return 3;
        if (be instanceof BarrelBlockEntity) return 4;
        if (be instanceof SpawnerBlockEntity) return 5;
        if (be instanceof HopperBlockEntity) return 6;
        if (be instanceof AbstractFurnaceBlockEntity) return 7;
        if (be instanceof DispenserBlockEntity) return 8;
        return -1;
    }

    public static void render() {
        Minecraft mc = Minecraft.getInstance();
        Config config = Config.get();
        if (mc.player == null) return;
        if (config.spawner) {
            for (BlockPos pos : spawners) {
                // solid white, slightly larger than the block so it covers it
                Gizmos.cuboid(new AABB(pos).inflate(0.002),
                        GizmoStyle.strokeAndFill(0xFFFFFFFF, 2.0f, 0xFFFFFFFF)).setAlwaysOnTop();
            }
        }
        if (!config.esp) return;
        Vec3 from = null;
        if (config.tracers) {
            var camera = mc.gameRenderer.getMainCamera();
            from = camera.position().add(new Vec3(camera.forwardVector()));
        }
        for (Hit hit : hits) {
            GizmoStyle style = config.filled
                    ? GizmoStyle.strokeAndFill(hit.color(), 2.0f, (hit.color() & 0x00FFFFFF) | 0x50000000)
                    : GizmoStyle.stroke(hit.color(), 2.0f);
            Gizmos.cuboid(new AABB(hit.pos()).deflate(0.06), style)
                    .setAlwaysOnTop();
            if (from != null) {
                Gizmos.line(from, Vec3.atCenterOf(hit.pos()), hit.color()).setAlwaysOnTop();
            }
        }
    }
}
