package ru.zed1ker.doublelevels;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Mod-owned server storage. It deliberately lives in the instance config
 * directory instead of the world's scoreboard/NBT data.
 */
public final class ProgressStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final java.lang.reflect.Type FILE_TYPE = new TypeToken<Map<String, StoredPlayer>>() {}.getType();
    private final Path file;
    private final Map<UUID, StoredPlayer> players = new HashMap<>();
    private boolean dirty;

    public ProgressStore() {
        this.file = FabricLoader.getInstance().getConfigDir().resolve("doublelevels").resolve("progress.json");
    }

    public synchronized void load() {
        players.clear();
        if (!Files.exists(file)) return;
        try (Reader reader = Files.newBufferedReader(file)) {
            Map<String, StoredPlayer> loaded = GSON.fromJson(reader, FILE_TYPE);
            if (loaded != null) {
                loaded.forEach((uuid, data) -> {
                    try { players.put(UUID.fromString(uuid), data == null ? new StoredPlayer() : data); }
                    catch (IllegalArgumentException ignored) { }
                });
            }
        } catch (IOException | RuntimeException exception) {
            System.err.println("[Double Levels] Could not read " + file + ": " + exception.getMessage());
        }
        dirty = false;
    }

    public synchronized void save() {
        if (!dirty && Files.exists(file)) return;
        try {
            Files.createDirectories(file.getParent());
            Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(temporary)) {
                Map<String, StoredPlayer> serializable = new HashMap<>();
                players.forEach((uuid, data) -> serializable.put(uuid.toString(), data));
                GSON.toJson(serializable, FILE_TYPE, writer);
            }
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
        } catch (IOException exception) {
            System.err.println("[Double Levels] Could not save " + file + ": " + exception.getMessage());
        }
    }

    public synchronized void saveIfDirty() {
        if (dirty) save();
    }

    public synchronized int get(ServerPlayer player, String key) {
        return data(player).values.getOrDefault(key, 0);
    }

    public synchronized void set(ServerPlayer player, String key, int value) {
        data(player).values.put(key, Math.max(0, value));
        dirty = true;
    }

    public synchronized void add(ServerPlayer player, String key, int amount) {
        set(player, key, get(player, key) + amount);
    }

    public synchronized boolean hasAchievement(ServerPlayer player, String key) {
        return data(player).achievements.contains(key);
    }

    public synchronized void markAchievement(ServerPlayer player, String key) {
        data(player).achievements.add(key);
        dirty = true;
    }

    private StoredPlayer data(ServerPlayer player) {
        return players.computeIfAbsent(player.getUUID(), ignored -> new StoredPlayer());
    }

    private static final class StoredPlayer {
        private final Map<String, Integer> values = new HashMap<>();
        private final Set<String> achievements = new HashSet<>();
    }
}


