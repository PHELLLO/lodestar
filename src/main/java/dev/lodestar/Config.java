package dev.lodestar;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Settings, saved to config/lodestar.json. */
public final class Config {
    public static final String[] TYPES = {"Chests", "Trapped chests", "Ender chests", "Shulkers",
            "Barrels", "Spawners", "Hoppers", "Furnaces", "Dispensers"};
    public static final String[] COLOR_NAMES = {"Orange", "Red", "Purple", "Pink", "Brown",
            "Green", "Gray", "Blue", "White", "Yellow", "Cyan"};
    public static final int[] COLORS = {0xFFFFAA00, 0xFFFF4040, 0xFFAA00FF, 0xFFFF55FF, 0xFFB5793A,
            0xFF00FF66, 0xFF9A9A9A, 0xFF5599FF, 0xFFFFFFFF, 0xFFFFFF33, 0xFF33FFFF};

    public boolean esp;
    public boolean tracers;
    public boolean finder;
    public boolean sound;
    public boolean playerBlocks;
    public boolean map;
    public boolean anchors;
    public boolean villagers;
    public boolean spawner = true;
    public boolean filled = true;
    public boolean shulkerAlerts = true;
    public boolean logging = true;
    public boolean baseList = true;
    public boolean[] show = {true, true, true, true, true, true, true, true, true};
    public int[] color = {0, 1, 2, 3, 4, 5, 6, 7, 8};
    public int range = 32;      // chunks, capped by render distance
    public int flySpeed = 2;    // 1 to 5
    public int minScore = 30;   // base score needed for an alert

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instance;

    public static Config get() {
        if (instance == null) instance = load();
        return instance;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("lodestar.json");
    }

    private static Config load() {
        try {
            Config c = GSON.fromJson(Files.readString(file()), Config.class);
            if (c != null && c.show != null && c.color != null
                    && c.show.length == TYPES.length && c.color.length == TYPES.length) {
                return c;
            }
        } catch (IOException | RuntimeException ignored) {
            // missing or damaged file: use defaults
        }
        return new Config();
    }

    public void save() {
        try {
            Files.writeString(file(), GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[Lodestar] Could not save settings: " + e.getMessage());
        }
    }
}
