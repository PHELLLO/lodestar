package dev.lodestar;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;

/**
 * Rates chunks by how much they look like a player base, highlights player-placed
 * blocks, and remembers which chunks have been searched. Scans a few chunks per tick.
 */
public final class BaseScorer {
    public record Base(int x, int y, int z, int score, String dimension) {}

    private static final int CHUNKS_PER_TICK = 12;
    private static final int PLAYER_COLOR = 0xFFFF8800;

    private static final List<Base> bases = new ArrayList<>();
    private static final Map<String, Set<Long>> searched = new HashMap<>();
    private static final Map<Long, List<BlockPos>> playerBlocks = new HashMap<>();
    private static Level world;
    private static int cursor;

    public static List<Base> bases() {
        return bases;
    }

    public static Set<Long> searched(String dimension) {
        return searched.getOrDefault(dimension, Set.of());
    }

    public static void clearBases() {
        bases.clear();
    }

    public static void tick(Minecraft mc) {
        if (mc.level != world) {
            world = mc.level;
            playerBlocks.clear();
            cursor = 0;
            if (mc.level == null) {
                bases.clear();
                searched.clear();
            }
        }
        Config config = Config.get();
        if (!config.playerBlocks) playerBlocks.clear();
        if (mc.level == null || mc.player == null) return;
        if (!config.finder && !config.playerBlocks && !config.map) return;

        int radius = Math.min(config.range, mc.options.getEffectiveRenderDistance());
        int side = radius * 2 + 1;
        ChunkPos center = mc.player.chunkPosition();
        for (int n = 0; n < CHUNKS_PER_TICK; n++) {
            cursor = (cursor + 1) % (side * side);
            int cx = center.x - radius + cursor % side;
            int cz = center.z - radius + cursor / side;
            LevelChunk chunk = mc.level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
            if (chunk != null) scan(mc, chunk, cx, cz);
        }
        // forget highlights in chunks that are now out of range
        playerBlocks.keySet().removeIf(key -> {
            ChunkPos p = new ChunkPos(key);
            return Math.abs(p.x - center.x) > radius || Math.abs(p.z - center.z) > radius;
        });
    }

    private static void scan(Minecraft mc, LevelChunk chunk, int cx, int cz) {
        Config config = Config.get();
        String dimension = mc.level.dimension().identifier().toString();
        long key = ChunkPos.asLong(cx, cz);
        searched.computeIfAbsent(dimension, d -> new HashSet<>()).add(key);

        double score = 0;
        int lowestY = Integer.MAX_VALUE;
        for (BlockEntity be : chunk.getBlockEntities().values()) {
            double points = 0;
            if (be instanceof ShulkerBoxBlockEntity) points = config.shulkerAlerts ? 30 : 3;
            else if (be instanceof EnderChestBlockEntity) points = 5;
            else if (be instanceof ChestBlockEntity || be instanceof HopperBlockEntity) points = 3;
            else if (be instanceof BarrelBlockEntity || be instanceof AbstractFurnaceBlockEntity) points = 2;
            else if (be instanceof DispenserBlockEntity) points = 0.5;
            if (points > 0) {
                score += points;
                lowestY = Math.min(lowestY, be.getBlockPos().getY());
            }
        }

        List<BlockPos> marked = new ArrayList<>();
        int crafting = 0, farmland = 0, rails = 0, obsidian = 0, anchors = 0;
        boolean bell = false;
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section.hasOnlyAir() || !section.maybeHas(BaseScorer::interesting)) continue;
            int baseY = chunk.getSectionYFromSectionIndex(i) * 16;
            for (int x = 0; x < 16; x++) {
                for (int y = 0; y < 16; y++) {
                    for (int z = 0; z < 16; z++) {
                        BlockState state = section.getBlockState(x, y, z);
                        if (!interesting(state)) continue;
                        if (state.is(Blocks.BELL)) { bell = true; continue; }
                        if (state.is(Blocks.FARMLAND)) { farmland++; continue; }
                        if (state.is(BlockTags.RAILS)) { rails++; continue; }
                        if (state.is(Blocks.OBSIDIAN)) { obsidian++; continue; }
                        if (state.is(Blocks.RESPAWN_ANCHOR)) { anchors++; continue; }
                        if (state.is(Blocks.BEACON)) score += 30;
                        else if (state.is(Blocks.ENCHANTING_TABLE)) score += 15;
                        else if (state.is(Blocks.CRAFTING_TABLE)) crafting++;
                        else score += 8; // anvil or brewing stand
                        BlockPos pos = new BlockPos(cx * 16 + x, baseY + y, cz * 16 + z);
                        marked.add(pos);
                        lowestY = Math.min(lowestY, pos.getY());
                    }
                }
            }
        }
        if (config.playerBlocks) playerBlocks.put(key, marked);

        score += Math.min(crafting * 3, 9) + Math.min(farmland * 0.5, 10) + Math.min(rails * 0.2, 5)
                + Math.min(obsidian * 0.5, 8) + Math.min(anchors * 20, 40);
        int villagers = 0;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof Villager && entity.chunkPosition().x == cx && entity.chunkPosition().z == cz) villagers++;
        }
        score += Math.min(villagers, 5) + Math.min(SoundDetector.countIn(cx, cz) * 5, 15);
        if (bell) score /= 2; // most likely a natural village

        if (config.finder && score >= config.minScore) {
            int y = lowestY == Integer.MAX_VALUE ? mc.player.getBlockY() : lowestY;
            report(mc, new Base(cx * 16 + 8, y, cz * 16 + 8, (int) score, dimension));
        }
    }

    private static boolean interesting(BlockState state) {
        return state.is(Blocks.BEACON) || state.is(Blocks.ENCHANTING_TABLE) || state.is(Blocks.CRAFTING_TABLE)
                || state.is(Blocks.BREWING_STAND) || state.is(BlockTags.ANVIL) || state.is(Blocks.FARMLAND)
                || state.is(BlockTags.RAILS) || state.is(Blocks.OBSIDIAN) || state.is(Blocks.RESPAWN_ANCHOR)
                || state.is(Blocks.BELL);
    }

    /** Neighbouring chunks count as one base; keep the best one. */
    private static void report(Minecraft mc, Base found) {
        for (int i = 0; i < bases.size(); i++) {
            Base old = bases.get(i);
            if (old.dimension().equals(found.dimension())
                    && Math.abs(old.x() - found.x()) <= 48 && Math.abs(old.z() - found.z()) <= 48) {
                if (found.score() > old.score()) bases.set(i, found);
                return;
            }
        }
        bases.add(found);
        String line = "Possible base near X " + found.x() + ", Y " + found.y() + ", Z " + found.z()
                + " (score " + found.score() + ") in " + found.dimension();
        mc.player.displayClientMessage(Component.literal("[Lodestar] " + line), false);
        if (!Config.get().logging) return;
        Path file = FabricLoader.getInstance().getConfigDir().resolve("lodestar-bases.txt");
        try {
            Files.writeString(file, line + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            mc.player.displayClientMessage(Component.literal("[Lodestar] Could not save to log"), false);
        }
    }

    public static void render() {
        if (!Config.get().playerBlocks) return;
        for (List<BlockPos> list : playerBlocks.values()) {
            for (BlockPos pos : list) {
                Gizmos.cuboid(new AABB(pos).deflate(0.06), GizmoStyle.stroke(PLAYER_COLOR, 2.0f)).setAlwaysOnTop();
            }
        }
    }
}
