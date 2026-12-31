package dev.lodestar;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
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
    public static boolean esp;
    public static boolean tracers;
    public static boolean finder;

    /** Storage blocks in one chunk before it is reported as a possible base. */
    private static final int BASE_THRESHOLD = 6;

    private record Hit(BlockPos pos, int color) {}

    private static final List<Hit> hits = new ArrayList<>();
    private static final Set<Long> reported = new HashSet<>();
    private static Level world;
    private static int timer;

    public static void tick(Minecraft mc) {
        if (mc.level != world) {
            world = mc.level;
            hits.clear();
            reported.clear();
        }
        if (mc.level == null || mc.player == null) return;
        if (!esp && !finder) {
            hits.clear();
            return;
        }
        if (++timer < 10) return; // rescan twice a second
        timer = 0;
        hits.clear();

        ChunkPos center = mc.player.chunkPosition();
        int radius = mc.options.getEffectiveRenderDistance();
        for (int cx = center.x - radius; cx <= center.x + radius; cx++) {
            for (int cz = center.z - radius; cz <= center.z + radius; cz++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                int count = 0;
                boolean shulker = false;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    int color = color(be);
                    if (color == 0) continue;
                    hits.add(new Hit(be.getBlockPos(), color));
                    if (!(be instanceof SpawnerBlockEntity)) count++;
                    if (be instanceof ShulkerBoxBlockEntity) shulker = true;
                }
                if (finder && (shulker || count >= BASE_THRESHOLD)
                        && reported.add(ChunkPos.asLong(cx, cz))) {
                    report(mc, cx * 16 + 8, cz * 16 + 8, count, shulker);
                }
            }
        }
    }

    private static int color(BlockEntity be) {
        if (be instanceof TrappedChestBlockEntity) return 0xFFFF4040;
        if (be instanceof ChestBlockEntity) return 0xFFFFAA00;
        if (be instanceof EnderChestBlockEntity) return 0xFFAA00FF;
        if (be instanceof ShulkerBoxBlockEntity) return 0xFFFF55FF;
        if (be instanceof BarrelBlockEntity) return 0xFFB5793A;
        if (be instanceof SpawnerBlockEntity) return 0xFF00FF66;
        if (be instanceof HopperBlockEntity) return 0xFF9A9A9A;
        if (be instanceof AbstractFurnaceBlockEntity) return 0xFF5599FF;
        if (be instanceof DispenserBlockEntity) return 0xFFCCCCCC;
        return 0;
    }

    private static void report(Minecraft mc, int x, int z, int count, boolean shulker) {
        String line = "Possible base near X " + x + ", Z " + z + " (" + count + " storage blocks"
                + (shulker ? ", shulker found" : "") + ") in " + mc.level.dimension().identifier();
        mc.player.displayClientMessage(Component.literal("[Lodestar] " + line), false);
        Path file = FabricLoader.getInstance().getConfigDir().resolve("lodestar-bases.txt");
        try {
            Files.writeString(file, line + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            mc.player.displayClientMessage(Component.literal("[Lodestar] Could not save to log"), false);
        }
    }

    public static void render() {
        Minecraft mc = Minecraft.getInstance();
        if (!esp || mc.player == null) return;
        Vec3 from = null;
        if (tracers) {
            var camera = mc.gameRenderer.getMainCamera();
            from = camera.position().add(new Vec3(camera.forwardVector()));
        }
        for (Hit hit : hits) {
            Gizmos.cuboid(new AABB(hit.pos()).deflate(0.06), GizmoStyle.stroke(hit.color(), 2.0f))
                    .setAlwaysOnTop();
            if (from != null) {
                Gizmos.line(from, Vec3.atCenterOf(hit.pos()), hit.color()).setAlwaysOnTop();
            }
        }
    }
}
