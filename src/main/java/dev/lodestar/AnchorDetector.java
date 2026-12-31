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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Highlights respawn anchors in yellow. */
public final class AnchorDetector {
    private static final int COLOR = 0xFFFFFF00;
    private static final List<BlockPos> anchors = new ArrayList<>();
    private static final Set<Long> reported = new HashSet<>();
    private static Level world;
    private static int timer;

    public static void tick(Minecraft mc) {
        if (mc.level != world) {
            world = mc.level;
            anchors.clear();
            reported.clear();
        }
        Config config = Config.get();
        if (!config.anchors || mc.level == null || mc.player == null) {
            anchors.clear();
            return;
        }
        if (++timer < 20) return; // rescan once a second
        timer = 0;
        anchors.clear();

        ChunkPos center = mc.player.chunkPosition();
        int radius = Math.min(config.range, mc.options.getEffectiveRenderDistance());
        for (int cx = center.x - radius; cx <= center.x + radius; cx++) {
            for (int cz = center.z - radius; cz <= center.z + radius; cz++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
                if (chunk != null) scan(mc, chunk, cx, cz);
            }
        }
    }

    private static void scan(Minecraft mc, LevelChunk chunk, int cx, int cz) {
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            // the palette check skips almost every section without reading its blocks
            if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(Blocks.RESPAWN_ANCHOR))) continue;
            int baseY = chunk.getSectionYFromSectionIndex(i) * 16;
            for (int x = 0; x < 16; x++) {
                for (int y = 0; y < 16; y++) {
                    for (int z = 0; z < 16; z++) {
                        if (!section.getBlockState(x, y, z).is(Blocks.RESPAWN_ANCHOR)) continue;
                        BlockPos pos = new BlockPos(cx * 16 + x, baseY + y, cz * 16 + z);
                        anchors.add(pos);
                        if (reported.add(pos.asLong())) {
                            mc.player.displayClientMessage(Component.literal("[Lodestar] Respawn anchor at "
                                    + pos.getX() + ", " + pos.getY() + ", " + pos.getZ()), false);
                        }
                    }
                }
            }
        }
    }

    public static void render() {
        Minecraft mc = Minecraft.getInstance();
        Config config = Config.get();
        if (!config.anchors || mc.player == null) return;
        var camera = mc.gameRenderer.getMainCamera();
        Vec3 from = camera.position().add(new Vec3(camera.forwardVector()));
        for (BlockPos pos : anchors) {
            Gizmos.cuboid(new AABB(pos).inflate(0.002),
                    GizmoStyle.strokeAndFill(COLOR, 2.5f, 0x80FFFF00)).setAlwaysOnTop();
            if (config.tracers) {
                Gizmos.line(from, Vec3.atCenterOf(pos), COLOR).setAlwaysOnTop();
            }
        }
    }
}
