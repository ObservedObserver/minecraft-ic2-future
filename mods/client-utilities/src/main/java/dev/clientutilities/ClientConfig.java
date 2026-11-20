package dev.clientutilities;

import com.google.gson.GsonBuilder;
import java.nio.file.*;
import java.util.*;

/** Only preferences persist. Enabled flags, targets and input ownership never do. */
public final class ClientConfig {
    public int schema = 1;
    public int catchDelay = 6;
    public int castDelay = 14;
    public static final int MAX_HIGHLIGHT_RANGE = 128;
    public int highlightRange = 32;
    public int hunger = 14;
    public double range = 3;
    public boolean throughWalls = false;
    public double wallsRange = 3.5;
    public boolean autoCast = true;
    public boolean switchRod = true;
    // Use a new key so the old default ("rotate": true) does not carry over.
    public boolean faceTarget = false;
    public boolean players = false;
    public boolean animals = false;
    public boolean ignoreNamed = true;
    public boolean hud = true;
    public List<String> weapons = new ArrayList<>(List.of("ic2:nano_saber"));
    public List<String> friends = new ArrayList<>();
    public List<String> excludedFood = new ArrayList<>(List.of("minecraft:golden_apple", "minecraft:enchanted_golden_apple",
        "minecraft:chorus_fruit", "minecraft:pufferfish", "minecraft:poisonous_potato", "minecraft:rotten_flesh",
        "minecraft:spider_eye", "minecraft:suspicious_stew", "minecraft:chicken"));

    public void normalize() {
        schema = 1;
        catchDelay = Math.clamp(catchDelay, 1, 15);
        castDelay = Math.clamp(castDelay, 5, 100);
        highlightRange = Math.clamp(highlightRange, 1, MAX_HIGHLIGHT_RANGE);
        hunger = Math.clamp(hunger, 1, 19);
        range = Double.isFinite(range) ? Math.clamp(range, 1, 4.5) : 3;
        wallsRange = Double.isFinite(wallsRange) ? Math.clamp(wallsRange, 0, 4.5) : 3.5;
        weapons = clean(weapons); friends = clean(friends); excludedFood = clean(excludedFood);
    }
    private static List<String> clean(List<String> list) {
        if (list == null) return new ArrayList<>();
        return new ArrayList<>(list.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).distinct().limit(256).toList());
    }
    public static ClientConfig load(Path path) throws java.io.IOException {
        if (!Files.exists(path)) return new ClientConfig();
        try {
            var config = new GsonBuilder().create().fromJson(Files.readString(path), ClientConfig.class);
            if (config == null) throw new IllegalArgumentException("Empty configuration");
            config.normalize(); return config;
        } catch (RuntimeException ex) {
            throw new java.io.IOException("Invalid configuration; file preserved: " + path, ex);
        }
    }
    public void save(Path path) throws java.io.IOException {
        normalize(); Files.createDirectories(path.getParent());
        Path temp = Files.createTempFile(path.getParent(), "client-utilities-", ".tmp");
        try {
            Files.writeString(temp, new GsonBuilder().setPrettyPrinting().create().toJson(this) + "\n");
            try { Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException ex) { Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temp); }
    }
}
